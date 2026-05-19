package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.EmailService;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.JobIdHolder;
import meetings.minutes.client.MinutesAsyncClient;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.client.error.AiProviderFailureLogger;
import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncStatus;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesAsyncRequestDto;
import meetings.minutes.service.model.MinutesAsyncStatusDto;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 비동기 회의록 생성 파이프라인 구현체이다.
 *
 * <p>
 * 호출자/맥락: `MinutesAsyncController`의 시작 API와 `MinutesAsyncPollingScheduler`의 주기 실행이
 * 이 서비스의 진입점(`startJob`, `pollJob`)을 호출한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>작업 생성, STT submit, STT poll, Minutes 생성의 단계적 오케스트레이션</li>
 *   <li>단계별 상태(sttStatus/minutesStatus)와 전체 상태(status) 일관성 보장</li>
 *   <li>성공/실패 시 단일 알림 발송 보장(notificationSentAt)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller/Scheduler -> PipelineService -> STT Service/Minutes Service -> Job Repository
 *
 * <p>
 * 부작용: DB 상태 변경, 외부 STT/Gemini 호출 트리거, 이메일 발송, provider 전용 실패 로그 기록
 *
 * <p>
 * 아주 친절한 설명: 이 클래스는 긴 작업을 "submit"과 "poll"로 나눠 서버 안정성을 높인다.
 * 한 단계가 실패해도 사용자 오류 메시지와 개발자 상세 정보를 분리해 남긴다.
 * 또한 알림은 1회만 보내도록 보호 로직을 둔다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinutesAsyncPipelineServiceImpl implements MinutesAsyncPipelineService {

    private static final int POLL_INTERVAL_SECONDS = 10;
    private static final int MAX_POLL_ATTEMPTS = 180;
    private static final Duration POLL_TIMEOUT = Duration.ofMinutes(30);

    private static final int AI_POLL_INTERVAL_SECONDS = 10;
    private static final int AI_MAX_POLL_ATTEMPTS = 90;  // 15 minutes at 10s intervals
    private static final Duration AI_POLL_TIMEOUT = Duration.ofMinutes(15);

    private final MinutesAsyncJobRepository jobRepository;
    private final SttService sttService;
    private final MinutesService minutesService;
    private final MinutesAsyncClient minutesAsyncClient;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final MembershipQueryService membershipQueryService;
    private final MinutesDocumentEmailService minutesDocumentEmailService;
    private final AiProviderFailureLogger aiProviderFailureLogger;

    @Autowired
    @Lazy
    private MinutesAsyncPipelineService self;

    /**
     * 비동기 작업을 생성하고 submit 단계를 비동기로 시작한다.
     *
     * <p>
     * 데이터 흐름: request -> MinutesAsyncJob(PENDING) 저장 -> self.processJob(jobId)
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 사용자가 즉시 jobId를 받게 하는 진입점이다.
     * 실제 STT 호출은 별도 비동기 메서드에서 진행되어 API 응답 지연을 줄인다.
     *
     * @param user 요청 사용자
     * @param request 비동기 작업 요청 DTO
     * @return 생성된 작업 ID
     */
    @Override
    @Transactional
    public Long startJob(User user, MinutesAsyncRequestDto request) {
        Session session = findSessionOrThrow(request.getSessionId());
        validateSessionCompanyAccess(user, session);
        updateSessionStatus(request.getSessionId(), SessionStatus.PROCESSING);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(request.getSessionId())
                .templateId(request.getTemplateId())
                .meetingDateTime(request.getMeetingDateTime())
                .status(MinutesAsyncJobStatus.PENDING)
                .sttStatus(MinutesAsyncJobStatus.PENDING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .startedAt(LocalDateTime.now())
                .pollAttempts(0)
                .build();

        MinutesAsyncJob savedJob = jobRepository.save(job);
        log.info("Minutes async job created. jobId={}, sessionId={}", savedJob.getId(), request.getSessionId());

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        JobIdHolder.set(savedJob.getId());
                        self.processJob(savedJob.getId(), user, request);
                    } finally {
                        JobIdHolder.clear();
                    }
                }
            });
        } else {
            try {
                JobIdHolder.set(savedJob.getId());
                self.processJob(savedJob.getId(), user, request);
            } finally {
                JobIdHolder.clear();
            }
        }

        return savedJob.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public MinutesAsyncStatusDto getJobStatus(User user, Long jobId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        Session session = findSessionOrThrow(job.getSessionId());
        validateSessionCompanyAccess(user, session);

        if (job.getStatus() == MinutesAsyncJobStatus.SUCCEEDED && job.getMinutesId() != null) {
            try {
                return MinutesAsyncStatusDto.of(job, minutesService.getMinutes(user, job.getMinutesId()));
            } catch (Exception e) {
                String message = e.getMessage() != null && !e.getMessage().isBlank()
                        ? e.getMessage()
                        : "unknown";
                return MinutesAsyncStatusDto.ofResultFetchFailure(job, "RESULT_FETCH_FAILED: " + message);
            }
        }
        return MinutesAsyncStatusDto.of(job);
    }

    /**
     * STT 비동기 submit 단계를 수행한다.
     *
     * <p>
     * 호출자/맥락: `startJob`이 self-proxy를 통해 호출한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: submit은 "외부 작업 접수" 단계다.
     * 여기서 실패하면 즉시 FAILED로 종료하고 실패 알림을 보낸다.
     *
     * @param jobId 처리할 작업 ID
     * @param user 요청 사용자 컨텍스트
     * @param request 세션/템플릿 요청 정보
     */
    @Override
    @Async
    public void processJob(Long jobId, User user, MinutesAsyncRequestDto request) {
        log.info("Starting STT submission for jobId={}", jobId);
        markSubmitStarted(jobId);

        try {
            SttAsyncSubmitResultDto submitResult = sttService.submitSessionAudioAsync(
                    request.getSessionId(),
                    user.getId(),
                    request.isUseRecoverySource(),
                    jobId);
            log.info("STT job submitted successfully. jobId={}, externalJobId={}", jobId, submitResult.getJobId());
            saveSubmitResult(jobId, submitResult);
        } catch (Exception e) {
            log.error("Failed to submit async STT job. jobId={}", jobId, e);
            markFailed(jobId,
                    MinutesAsyncJobStatus.FAILED,
                    MinutesAsyncJobStatus.PENDING,
                    "STT_SUBMIT_FAILED: " + e.getMessage());
            triggerFailureEmail(jobId);
        }
    }

    /**
     * 비동기 작업 상태를 polling하고 다음 단계로 전이시킨다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPollingScheduler.pollPendingJobs`가 주기적으로 호출한다.
     *
     * <p>
     * 데이터 흐름: job 조회 -> timeout/재시도 판단 -> STT poll -> (완료 시) STT 저장 -> Minutes 생성 -> 상태 확정
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 진행 중이면 nextPollAt을 갱신하고, 완료면 결과 저장 후 minutes를 생성한다.
     * 실패나 timeout이면 원인 코드를 errorMessage에 남기고 FAILED로 종료한다.
     *
     * @param jobId polling 대상 작업 ID
     */
    @Override
    public void pollJob(Long jobId) {
        Optional<MinutesAsyncJob> optionalJob = jobRepository.findById(jobId);
        if (optionalJob.isEmpty()) {
            return;
        }

        MinutesAsyncJob job = optionalJob.get();
        if (job.isTerminalStatus()) {
            return;
        }

        log.info("Polling minutes job. jobId={}, status={}, sttStatus={}, minutesStatus={}", 
                jobId, job.getStatus(), job.getSttStatus(), job.getMinutesStatus());

        // AI phase: if AI job already submitted, poll AI status
        if (job.getAiJobId() != null && !job.getAiJobId().isBlank()) {
            pollAiJob(jobId, job);
            return;
        }

        // STT phase: validate external job ID exists
        if (job.getExternalJobId() == null || job.getExternalJobId().isBlank()) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.FAILED,
                    MinutesAsyncJobStatus.PENDING,
                    "STT_SUBMIT_FAILED: external job id is missing");
            triggerFailureEmail(jobId);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        int nextAttemptCount = job.getPollAttempts() + 1;
        if (isPollTimedOut(job, now) || nextAttemptCount > MAX_POLL_ATTEMPTS) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.FAILED,
                    MinutesAsyncJobStatus.PENDING,
                    "STT_POLL_TIMEOUT: exceeded polling deadline");
            triggerFailureEmail(jobId);
            return;
        }

        SttAsyncPollResultDto pollResult;
        try {
            log.info("Polling STT job. jobId={}, externalJobId={}, attempt={}", jobId, job.getExternalJobId(), nextAttemptCount);
            pollResult = sttService.pollSessionAudioAsync(job.getExternalJobId(), jobId, job.getSessionId());
        } catch (Exception e) {
            log.warn("Transient poll error. jobId={}", jobId, e);
            if (nextAttemptCount >= MAX_POLL_ATTEMPTS) {
                markFailed(jobId,
                        MinutesAsyncJobStatus.FAILED,
                        MinutesAsyncJobStatus.PENDING,
                        "STT_POLL_TIMEOUT: exceeded retry limit");
                triggerFailureEmail(jobId);
                return;
            }
            reschedulePolling(jobId, "poll_error", nextAttemptCount, now.plusSeconds(POLL_INTERVAL_SECONDS));
            return;
        }

        String providerStatus = pollResult.getStatus() != null
                ? pollResult.getStatus().getExternalValue()
                : "unknown";

        if (pollResult.isCompleted()) {
            log.info("STT job completed. jobId={}, externalJobId={}", jobId, job.getExternalJobId());
        } else {
            log.info("STT job still processing. jobId={}, externalJobId={}, status={}", jobId, job.getExternalJobId(), providerStatus);
        }

        if (pollResult.isFailed()) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.FAILED,
                    MinutesAsyncJobStatus.PENDING,
                    "STT_POLL_FAILED: " + nullSafe(pollResult.getError()));
            triggerFailureEmail(jobId);
            return;
        }

        if (!pollResult.isCompleted()) {
            reschedulePolling(jobId, providerStatus, nextAttemptCount, now.plusSeconds(POLL_INTERVAL_SECONDS));
            return;
        }

        if (pollResult.getResult() == null) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.FAILED,
                    MinutesAsyncJobStatus.PENDING,
                    "STT_POLL_FAILED: completed status without transcript payload");
            triggerFailureEmail(jobId);
            return;
        }

        markMinutesRunning(jobId, providerStatus, nextAttemptCount);

        MinutesAsyncJob latestJob = jobRepository.findById(jobId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Async job not found. jobId=%s".formatted(jobId)));

        try {
            sttService.saveSessionSttResult(latestJob.getSessionId(), pollResult.getResult());

            Session session = sessionRepository.findById(latestJob.getSessionId())
                    .orElseThrow(() -> new ClientException(
                            ErrorCode.NOT_FOUND,
                            "Session not found. sessionId=%s".formatted(latestJob.getSessionId())));

            User owner = session.getCreatedBy();
            MinutesGenerationRequestDto generationRequest = MinutesGenerationRequestDto.builder()
                    .sessionId(latestJob.getSessionId())
                    .templateId(latestJob.getTemplateId())
                    .meetingDateTime(latestJob.getMeetingDateTime() != null ? latestJob.getMeetingDateTime() : LocalDateTime.now())
                    .build();

            // Submit AI async job instead of blocking call
            log.info("Submitting AI minutes generation job. jobId={}, sessionId={}", jobId, latestJob.getSessionId());
            markAiSubmitted(jobId);
            AiAsyncSubmitResultDto aiSubmitResult = minutesAsyncClient.submitAsyncJob(generationRequest);
            saveAiSubmitResult(jobId, aiSubmitResult);
        } catch (Exception e) {
            log.error("AI job submission failed after STT success. jobId={}", jobId, e);
            if (e instanceof AiProviderException providerException) {
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        providerException.getFailure());
                triggerFailureEmail(jobId);
                return;
            }
            markFailed(jobId,
                    MinutesAsyncJobStatus.SUCCEEDED,
                    MinutesAsyncJobStatus.FAILED,
                    "AI_SUBMIT_FAILED: " + e.getMessage());
            triggerFailureEmail(jobId);
        }
    }

    /**
     * AI 작업을 폴링하고 상태에 따라 전환한다.
     *
     * <p>
     * 호출자/맥락: pollJob()에서 AI 작업이 이미 제출된 경우 호출된다.
     *
     * <p>
     * 책임/계약: provider 구조화 실패가 포함된 poll 결과는 사용자 메시지와 개발자 상세를 분리해
     * {@code minutes_async_jobs}에 저장한다. 일반 실패는 기존 문자열 실패로 저장한다.
     *
     * <p>
     * 설명: Gemini quota 오류는 여기서 raw JSON이 아니라 {@link AiProviderFailure}로 들어온다.
     * 사용자 API와 실패 메일에는 {@code providerFailure.userMessage}만 흐른다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * @param jobId 대상 작업 ID
     * @param job 현재 작업 엔티티
     */
    private void pollAiJob(Long jobId, MinutesAsyncJob job) {
        LocalDateTime now = LocalDateTime.now();
        int nextAiAttemptCount = job.getAiPollAttempts() + 1;

        log.info("Polling AI job. jobId={}, aiJobId={}, attempt={}", jobId, job.getAiJobId(), nextAiAttemptCount);

        // Check AI timeout
        if (isAiPollTimedOut(job, now) || nextAiAttemptCount > AI_MAX_POLL_ATTEMPTS) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.SUCCEEDED,
                    MinutesAsyncJobStatus.FAILED,
                    "AI_POLL_TIMEOUT: exceeded AI polling deadline");
            triggerFailureEmail(jobId);
            return;
        }

        AiAsyncPollResultDto aiPollResult;
        try {
            aiPollResult = minutesAsyncClient.pollAsyncJob(job.getAiJobId());
        } catch (Exception e) {
            log.warn("Transient AI poll error. jobId={}", jobId, e);
            if (nextAiAttemptCount >= AI_MAX_POLL_ATTEMPTS) {
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        "AI_POLL_TIMEOUT: exceeded AI retry limit");
                triggerFailureEmail(jobId);
                return;
            }
            markAiPolling(jobId, AiAsyncStatus.PROCESSING, nextAiAttemptCount, now.plusSeconds(AI_POLL_INTERVAL_SECONDS));
            return;
        }

        if (aiPollResult.isFailed()) {
            AiProviderFailure providerFailure = aiPollResult.getProviderFailure();
            if (providerFailure != null) {
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        providerFailure);
            } else {
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        "AI_FAILED: " + nullSafe(aiPollResult.getError()));
            }
            triggerFailureEmail(jobId);
            return;
        }

        if (aiPollResult.isCompleted()) {
            log.info("AI job completed successfully. jobId={}, aiJobId={}", jobId, job.getAiJobId());
            if (aiPollResult.getResult() == null) {
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        "AI_FAILED: completed status without minutes result");
                triggerFailureEmail(jobId);
                return;
            }

            try {
                markAiCompleted(jobId, aiPollResult.getResult());
                sendDocumentEmail(jobId, aiPollResult.getResult());
            } catch (Exception e) {
                log.error("Failed to complete AI job. jobId={}", jobId, e);
                markFailed(jobId,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        "AI_FAILED: " + e.getMessage());
                triggerFailureEmail(jobId);
            }
            return;
        }

        log.info("AI job is still processing. jobId={}, aiJobId={}, status={}", jobId, job.getAiJobId(), aiPollResult.getStatus());

        // AI still processing, schedule next poll
        markAiPolling(jobId, aiPollResult.getStatus(), nextAiAttemptCount, now.plusSeconds(AI_POLL_INTERVAL_SECONDS));
    }

    private boolean isAiPollTimedOut(MinutesAsyncJob job, LocalDateTime now) {
        if (job.getStartedAt() == null) {
            return false;
        }
        return job.getStartedAt().plus(AI_POLL_TIMEOUT).isBefore(now);
    }

    /**
     * Recovers an asynchronous job stuck in PENDING status and restarts processing.
     *
     * <p>
     * Description: Restores the user context and request data to re-invoke `processJob`.
     *
     * @param jobId The ID of the asynchronous job to recover
     */
    @Override
    @Transactional
    public void recoverJob(Long jobId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.getStatus() != MinutesAsyncJobStatus.PENDING) {
            return;
        }

        log.info("Recovering stuck PENDING job. jobId={}", jobId);

        Session session = sessionRepository.findById(job.getSessionId())
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session not found. sessionId=%s".formatted(job.getSessionId())));

        User owner = session.getCreatedBy();
        MinutesAsyncRequestDto request = MinutesAsyncRequestDto.builder()
                .sessionId(job.getSessionId())
                .templateId(job.getTemplateId())
                .meetingDateTime(job.getMeetingDateTime())
                .build();

        try {
            JobIdHolder.set(jobId);
            self.processJob(jobId, owner, request);
        } finally {
            JobIdHolder.clear();
        }
    }

    /**
     * submit 시작 상태를 기록한다.
     *
     * <p>
     * 부작용: job 상태를 RUNNING/PENDING 조합으로 갱신하고 저장한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: submit 직전에 상태를 RUNNING으로 올려 scheduler가 추적할 수 있게 한다.
     * 이미 종료된 작업은 중복 변경하지 않는다.
     *
     * @param jobId 대상 작업 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markSubmitStarted(Long jobId) {
        try {
            MinutesAsyncJob job = findJobOrThrow(jobId);
            if (job.isTerminalStatus()) {
                return;
            }

            job.updateStatus(MinutesAsyncJobStatus.RUNNING);
            job.updateSttStatus(MinutesAsyncJobStatus.RUNNING);
            job.updateMinutesStatus(MinutesAsyncJobStatus.PENDING);
            job.setStartedAt(job.getStartedAt() != null ? job.getStartedAt() : LocalDateTime.now());
            jobRepository.save(job);
        } catch (ObjectOptimisticLockingFailureException e) {
            log.warn("Another thread already started the job. jobId={}", jobId);
        }
    }

    /**
     * submit 결과(외부 jobId, provider status)를 저장한다.
     *
     * <p>
     * 계약 정보: submit 결과에 외부 jobId가 없으면 서버 예외를 발생시킨다.
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 외부 jobId는 이후 poll 단계의 유일한 키다.
     * 비어 있으면 즉시 실패 처리로 넘어가야 후속 장애를 줄일 수 있다.
     *
     * @param jobId 대상 작업 ID
     * @param submitResult STT submit 결과 DTO
     * @throws ClientException submit 결과에 외부 job ID가 없는 경우
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void saveSubmitResult(Long jobId, SttAsyncSubmitResultDto submitResult) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        if (submitResult == null || submitResult.getJobId() == null || submitResult.getJobId().isBlank()) {
            throw new ClientException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT_SUBMIT_FAILED: missing external async job id");
        }

        job.setExternalJobId(submitResult.getJobId());
        job.setSttProviderStatus(submitResult.getStatus() != null
                ? submitResult.getStatus().getExternalValue()
                : SttAsyncStatus.UNKNOWN.getExternalValue());
        job.setPollAttempts(0);
        job.setNextPollAt(LocalDateTime.now().plusSeconds(POLL_INTERVAL_SECONDS));
        jobRepository.save(job);
    }

    /**
     * 다음 poll 시각과 상태를 재예약한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 아직 완료되지 않은 작업은 다음 확인 시각을 저장해 큐처럼 처리한다.
     * provider 상태 문자열도 함께 남겨 운영 관찰성을 높인다.
     *
     * @param jobId 대상 작업 ID
     * @param providerStatus 외부 제공자 상태 문자열
     * @param attemptCount 누적 poll 시도 횟수
     * @param nextPollAt 다음 poll 예정 시각
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void reschedulePolling(Long jobId, String providerStatus, int attemptCount, LocalDateTime nextPollAt) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        job.setSttProviderStatus(providerStatus);
        job.setPollAttempts(attemptCount);
        job.setNextPollAt(nextPollAt);
        jobRepository.save(job);
    }

    /**
     * STT 완료 후 Minutes 생성 단계 진입 상태로 전이한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * @param jobId 대상 작업 ID
     * @param providerStatus 외부 제공자 상태
     * @param attemptCount 누적 poll 시도 횟수
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: STT가 끝나면 minutes 단계를 RUNNING으로 바꿔 다음 책임이 어디인지 명확히 표시한다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markMinutesRunning(Long jobId, String providerStatus, int attemptCount) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        job.updateSttStatus(MinutesAsyncJobStatus.SUCCEEDED);
        job.updateMinutesStatus(MinutesAsyncJobStatus.RUNNING);
        job.setSttProviderStatus(providerStatus);
        job.setPollAttempts(attemptCount);
        job.setNextPollAt(null);
        jobRepository.save(job);
    }

    /**
     * 작업을 성공 상태로 확정한다.
     *
     * <p>
     * 부작용: minutesId 저장, 사용자/개발자 오류 필드 제거, 전체 상태를 SUCCEEDED로 갱신한다.
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 성공 확정 시 poll 예약은 제거되어 추가 재시도가 발생하지 않는다.
     *
     * @param jobId 대상 작업 ID
     * @param minutesId 생성된 회의록 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markSucceeded(Long jobId, Long minutesId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        log.info("Minutes async job succeeded. jobId={}, minutesId={}", jobId, minutesId);

        job.updateMinutesStatus(MinutesAsyncJobStatus.SUCCEEDED);
        job.setMinutesId(minutesId);
        job.clearErrorDetails();
        job.setNextPollAt(null);
        job.updateStatus(MinutesAsyncJobStatus.SUCCEEDED);
        jobRepository.save(job);
        updateSessionStatus(job.getSessionId(), SessionStatus.COMPLETED);
    }

    /**
     * 일반 문자열 오류로 작업을 실패 상태로 확정한다.
     *
     * <p>
     * 호출자/맥락: STT 실패, polling timeout, provider로 분류되지 않은 AI 실패에서 호출한다.
     *
     * <p>
     * 책임/계약: {@code errorMessage}는 status API와 실패 메일에 그대로 노출될 수 있는 값이어야 한다.
     * 이 overload는 provider 개발자 상세 컬럼과 전용 provider 로그를 채우지 않는다.
     *
     * <p>
     * 아주 친절한 설명: 일반 실패는 기존 호환성을 위해 문자열 메시지만 저장한다.
     * Google quota 같은 provider 실패는 {@link #markFailed(Long, MinutesAsyncJobStatus, MinutesAsyncJobStatus, AiProviderFailure)}
     * overload를 사용한다.
     * 반환값: 반환값 없음
     *
     * @param jobId 대상 작업 ID
     * @param sttStatus 실패 시점의 STT 단계 상태
     * @param minutesStatus 실패 시점의 Minutes 단계 상태
     * @param errorMessage 사용자에게 노출 가능한 실패 메시지
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markFailed(Long jobId,
                              MinutesAsyncJobStatus sttStatus,
                              MinutesAsyncJobStatus minutesStatus,
                              String errorMessage) {
        markFailed(jobId, sttStatus, minutesStatus, errorMessage, null);
    }

    /**
     * provider 구조화 실패로 작업을 실패 상태로 확정한다.
     *
     * <p>
     * 호출자/맥락: Gemini 호출 실패가 {@link AiProviderException} 또는 {@code AiAsyncPollResultDto.providerFailure}
     * 형태로 전달된 경우 호출한다.
     *
     * <p>
     * 책임/계약: {@code error_message}에는 사용자 안전 메시지만 저장하고,
     * {@code error_code}, {@code developer_error_message}, {@code error_metadata}, {@code retry_after_seconds}에는
     * 개발자/운영 진단 정보를 분리 저장한다.
     *
     * <p>
     * 부작용: 작업과 세션을 FAILED로 전환하고 {@code AI_PROVIDER_ERROR} 전용 로그를 남긴다.
     * 일반 로그와 사용자 API에는 provider 원문 JSON, prompt, API key를 남기지 않는다.
     *
     * <p>
     * 아주 친절한 설명: 같은 실패라도 사용자가 보는 문장과 개발자가 보는 원인을 다른 칸에 넣는 경로다.
     * 이 분리가 Gemini quota JSON 노출을 막는다.
     *
     * @param jobId 대상 작업 ID
     * @param sttStatus 실패 시점의 STT 단계 상태
     * @param minutesStatus 실패 시점의 Minutes 단계 상태
     * @param providerFailure 구조화된 provider 실패 정보
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markFailed(Long jobId,
                              MinutesAsyncJobStatus sttStatus,
                              MinutesAsyncJobStatus minutesStatus,
                              AiProviderFailure providerFailure) {
        markFailed(jobId, sttStatus, minutesStatus, providerFailure.getUserMessage(), providerFailure);
    }

    /**
     * 실패 상태 전환의 공통 저장 로직이다.
     *
     * <p>
     * 설명: providerFailure가 있으면 개발자 상세 필드와 전용 로그를 채우고,
     * 없으면 기존 문자열 실패 저장만 수행한다.
     */
    private void markFailed(Long jobId,
                            MinutesAsyncJobStatus sttStatus,
                            MinutesAsyncJobStatus minutesStatus,
                            String errorMessage,
                            AiProviderFailure providerFailure) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        log.info("Minutes async job failed. jobId={}, sttStatus={}, minutesStatus={}, errorCode={}, error={}",
                jobId,
                sttStatus,
                minutesStatus,
                providerFailure == null ? null : providerFailure.getErrorCode(),
                errorMessage);

        job.updateSttStatus(sttStatus);
        job.updateMinutesStatus(minutesStatus);
        job.updateStatus(MinutesAsyncJobStatus.FAILED);
        job.setErrorMessage(errorMessage);
        if (providerFailure != null) {
            job.setErrorDetails(
                    providerFailure.getErrorCode().name(),
                    providerFailure.getDeveloperMessage(),
                    providerFailure.toPersistentMetadata(),
                    providerFailure.getRetryAfterSeconds());
            aiProviderFailureLogger.logFailure(jobId, job, providerFailure);
        }
        job.setNextPollAt(null);
        job.setAiNextPollAt(null);
        jobRepository.save(job);
        updateSessionStatus(job.getSessionId(), SessionStatus.FAILED);
    }

    /**
     * AI 작업 제출 상태로 전환한다.
     *
     * <p>
     * 호출자/맥락: STT 완료 후 AI 비동기 작업을 제출하기 전에 호출된다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: STT가 완료되면 minutesStatus를 RUNNING으로 변경하여
     * AI 단계가 진행 중임을 표시한다.
     *
     * @param jobId 대상 작업 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markAiSubmitted(Long jobId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        log.info("AI job status changed to RUNNING. jobId={}, oldStatus={}", jobId, job.getMinutesStatus());

        job.updateMinutesStatus(MinutesAsyncJobStatus.RUNNING);
        jobRepository.save(job);
    }

    /**
     * AI 작업 제출 결과를 저장한다.
     *
     * <p>
     * 호출자/맥락: AI 비동기 작업 제출 후 호출된다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 외부 AI jobId와 다음 폴링 시각을 저장하여
     * 이후 폴링 단계에서 사용할 수 있게 한다.
     *
     * @param jobId 대상 작업 ID
     * @param submitResult AI 작업 제출 결과 DTO
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void saveAiSubmitResult(Long jobId, AiAsyncSubmitResultDto submitResult) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        if (submitResult == null || submitResult.getJobId() == null || submitResult.getJobId().isBlank()) {
            markFailed(jobId,
                    MinutesAsyncJobStatus.SUCCEEDED,
                    MinutesAsyncJobStatus.FAILED,
                    "AI_SUBMIT_FAILED: missing external AI job id");
            triggerFailureEmail(jobId);
            return;
        }

        log.info("AI job submitted successfully. jobId={}, aiJobId={}, aiStatus={}", 
                jobId, submitResult.getJobId(), submitResult.getStatus());

        job.setAiJobId(submitResult.getJobId());
        job.setAiStatus(submitResult.getStatus());
        job.setAiPollAttempts(0);
        job.setAiNextPollAt(LocalDateTime.now().plusSeconds(AI_POLL_INTERVAL_SECONDS));
        job.setNextPollAt(LocalDateTime.now().plusSeconds(AI_POLL_INTERVAL_SECONDS));
        jobRepository.save(job);
    }

    /**
     * AI 작업 폴링 상태를 갱신한다.
     *
     * <p>
     * 호출자/맥락: AI 작업이 아직 처리 중일 때 다음 폴링을 예약하기 위해 호출된다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: AI 작업이 아직 완료되지 않았으면 시도 횟수를 증가시키고
     * 다음 폴링 시각을 설정한다.
     *
     * @param jobId 대상 작업 ID
     * @param aiStatus 현재 AI 상태
     * @param attemptCount 누적 AI 폴링 시도 횟수
     * @param nextPollAt 다음 폴링 예정 시각
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markAiPolling(Long jobId, AiAsyncStatus aiStatus, int attemptCount, LocalDateTime nextPollAt) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        if (job.getAiStatus() != aiStatus) {
            log.info("AI job status changed. jobId={}, aiJobId={}, oldStatus={}, newStatus={}", 
                    jobId, job.getAiJobId(), job.getAiStatus(), aiStatus);
        }

        job.setAiStatus(aiStatus);
        job.setAiPollAttempts(attemptCount);
        job.setAiNextPollAt(nextPollAt);
        jobRepository.save(job);
    }

    /**
     * AI 작업 완료 상태로 전환하고 결과를 저장한다.
     *
     * <p>
     * 호출자/맥락: AI 작업이 성공적으로 완료되었을 때 호출된다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: AI 작업 결과를 받아 회의록 ID를 저장하고
     * 전체 작업을 성공 상태로 확정한다.
     *
     * @param jobId 대상 작업 ID
     * @param minutesResult 생성된 회의록 결과 DTO
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markAiCompleted(Long jobId, MinutesResultDto minutesResult) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isTerminalStatus()) {
            return;
        }

        log.info("AI job completed status update. jobId={}, minutesId={}", jobId, minutesResult.getId());

        job.updateMinutesStatus(MinutesAsyncJobStatus.SUCCEEDED);
        job.setMinutesId(minutesResult.getId());
        job.setAiStatus(AiAsyncStatus.COMPLETED);
        job.setAiNextPollAt(null);
        job.setErrorMessage(null);
        job.updateStatus(MinutesAsyncJobStatus.SUCCEEDED);
        jobRepository.save(job);
        updateSessionStatus(job.getSessionId(), SessionStatus.COMPLETED);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markEmailRunning(Long jobId, int requestedCount) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        job.markEmailRunning(requestedCount);
        jobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markEmailSkipped(Long jobId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        job.markEmailSkipped();
        jobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markEmailResult(Long jobId, MinutesDocumentEmailSendResultDto result) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        job.recordEmailResult(
                result.getRequestedRecipients(),
                result.getSentRecipients(),
                result.getFailedRecipients());
        jobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void markEmailFailed(Long jobId, List<String> recipients, String errorMessage) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        job.markEmailFailed(recipients, errorMessage);
        jobRepository.save(job);
    }

    /**
     * 알림 발송 플래그를 1회성으로 기록한다.
     *
     * <p>
     * 계약 정보: 이미 알림 발송 기록이 있으면 빈 Optional을 반환한다.
     *
     * <p>
     * 아주 친절한 설명: 성공/실패 분기에서 메일을 중복 발송하지 않기 위한 게이트 역할을 한다.
     *
     * @param jobId 대상 작업 ID
     * @return 이번 호출에서 알림 플래그가 처음 기록된 작업(Optional)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected Optional<MinutesAsyncJob> markNotificationSent(Long jobId) {
        MinutesAsyncJob job = findJobOrThrow(jobId);
        if (job.isNotificationSent()) {
            return Optional.empty();
        }

        job.setNotificationSentAt(LocalDateTime.now());
        return Optional.of(jobRepository.save(job));
    }

    private boolean isPollTimedOut(MinutesAsyncJob job, LocalDateTime now) {
        if (job.getStartedAt() == null) {
            return false;
        }
        return job.getStartedAt().plus(POLL_TIMEOUT).isBefore(now);
    }

    private MinutesAsyncJob findJobOrThrow(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Async job not found. jobId=%s".formatted(jobId)));
    }

    private void triggerFailureEmail(Long jobId) {
        Optional<MinutesAsyncJob> optionalJob = markNotificationSent(jobId);
        if (optionalJob.isEmpty()) {
            return;
        }

        MinutesAsyncJob job = optionalJob.get();
        Session session = sessionRepository.findById(job.getSessionId()).orElse(null);
        if (session == null || session.getCreatedBy() == null) {
            return;
        }
        
        Long userId = session.getCreatedBy().getId();
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.getEmail() == null) {
            return;
        }

        emailService.sendMinutesFailureEmail(
                user.getEmail(),
                job.getId(),
                nullSafe(job.getErrorMessage()));
    }

    private void sendDocumentEmail(Long jobId, MinutesResultDto minutesResult) {
        List<String> recipients = minutesResult.getEmailRecipients() == null
                ? List.of()
                : minutesResult.getEmailRecipients();

        try {
            if (recipients.isEmpty()) {
                markEmailSkipped(jobId);
                log.info("Automatic minutes document email skipped. jobId={}, minutesId={}", jobId, minutesResult.getId());
                return;
            }

            markEmailRunning(jobId, recipients.size());

            MinutesAsyncJob job = findJobOrThrow(jobId);
            Session session = findSessionOrThrow(job.getSessionId());
            User owner = session.getCreatedBy();
            MinutesDocumentEmailSendResultDto result = minutesDocumentEmailService.sendByMinutesId(
                    owner,
                    minutesResult.getId(),
                    recipients);
            markEmailResult(jobId, result);
            log.info("Automatic minutes document email completed. jobId={}, minutesId={}, requested={}, sent={}, failed={}",
                    jobId,
                    minutesResult.getId(),
                    result.getRequestedCount(),
                    result.getSentCount(),
                    result.getFailedCount());
        } catch (Exception e) {
            log.warn("Automatic minutes document email failed without rolling back minutes generation. jobId={}, minutesId={}",
                    jobId,
                    minutesResult.getId(),
                    e);
            markEmailFailed(jobId, recipients, "EMAIL_SEND_FAILED: " + nullSafe(e.getMessage()));
        }
    }

    private String nullSafe(String value) {
        return value == null ? "unknown" : value;
    }

    private void updateSessionStatus(Long sessionId, SessionStatus status) {
        Session session = sessionRepository.findById(sessionId).orElse(null);
        if (session == null) {
            return;
        }
        session.setStatus(status);
        sessionRepository.save(session);
    }

    private Session findSessionOrThrow(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session not found. sessionId=%s".formatted(sessionId)));
    }

    private void validateSessionCompanyAccess(User user, Session session) {
        Long userCompanyId = membershipQueryService.getCompanyIdFromUser(user.getId());
        Long sessionCompanyId = session.getCompany().getId();
        if (!userCompanyId.equals(sessionCompanyId)) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Session company does not match user's company. sessionId=%s, userId=%s"
                            .formatted(session.getId(), user.getId()));
        }
    }
}
