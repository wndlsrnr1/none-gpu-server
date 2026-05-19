package meetings.minutes.client.strategy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.client.MinutesAsyncClient;
import meetings.minutes.service.MinutesService;
import meetings.minutes.service.VendorConfigService;
import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncStatus;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Google Gemini 회의록 생성을 내부 ThreadPool로 비동기 실행하는 client adapter다.
 *
 * <p>
 * 호출자/맥락: {@code MinutesAsyncPipelineService}가 STT 성공 이후 AI minutes 생성을 제출하고 poll할 때
 * 호출한다. 내부적으로 동기 메서드 {@link MinutesService#generateMinutes(User, MinutesGenerationRequestDto)}를
 * {@code Callable}로 감싼다.
 *
 * <p>
 * 책임/계약:
 * <ul>
 *   <li>AI 생성 요청을 ThreadPool에 제출하고 내부 UUID jobId를 반환한다.</li>
 *   <li>{@code Future} 상태를 조회해 PROCESSING/COMPLETED/FAILED 결과로 변환한다.</li>
 *   <li>{@link AiProviderException}은 사용자 안전 메시지와 {@link AiProviderFailure}를 보존한 실패로 반환한다.</li>
 *   <li>완료/취소된 Future를 주기적으로 정리한다.</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Request DTO -> Callable -> ThreadPool -> Future -> AiAsyncPollResultDto.
 *
 * <p>
 * 설명: 이 client는 외부 provider의 진짜 비동기 job을 쓰는 대신 서버 내부에서 비동기 실행한다.
 * provider 실패 상세는 여기서 삼키지 않고 pipeline persistence까지 전달한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoogleVertexAsyncClient implements MinutesAsyncClient {

    private final MinutesService minutesService;
    private final VendorConfigService vendorConfigService;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;

    /**
     * Stores Future objects with their job IDs.
     * Key: internal job UUID
     * Value: Future containing the generation result
     */
    private final ConcurrentHashMap<String, Future<MinutesResultDto>> jobFutures = new ConcurrentHashMap<>();

    /**
     * ThreadPoolExecutor for executing AI generation tasks asynchronously.
     */
    private final ExecutorService executorService = new ThreadPoolExecutor(
            5,
            10,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    /**
     * 회의록 생성 요청을 내부 ThreadPool에 제출한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl}이 STT 결과 저장 후 AI 단계 시작 시 호출한다.
     *
     * <p>
     * 책임/계약: 활성 vendor 설정 존재 여부를 확인하고, session/user를 조회한 뒤 내부 jobId를 생성한다.
     * 실제 AI 생성은 background task에서 수행하고 이 메서드는 즉시 SUBMITTED 상태를 반환한다.
     *
     * <p>
     * 부작용: {@code jobFutures}에 Future를 저장하고 ThreadPool에 작업을 제출한다.
     *
     * <p>
     * 설명: 반환되는 jobId는 Google provider jobId가 아니라 서버 내부 UUID다.
     * provider 실패가 발생하면 task 내부 예외로 남았다가 {@link #pollAsyncJob(String)}에서 구조화된다.
     *
     * @param request 세션, 템플릿, 회의 일시를 담은 AI 생성 요청
     * @return 내부 AI jobId와 SUBMITTED 상태를 담은 결과
     */
    @Override
    public AiAsyncSubmitResultDto submitAsyncJob(MinutesGenerationRequestDto request) {
        vendorConfigService.getActiveConfig();

        String jobId = UUID.randomUUID().toString();
        log.info("AI async job submitted. jobId={}, sessionId={}", jobId, request.getSessionId());

        Session session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + request.getSessionId()));
        User user = session.getCreatedBy();

        Callable<MinutesResultDto> task = () -> {
            log.info("Starting AI minutes generation task. jobId={}", jobId);
            return minutesService.generateMinutes(user, request);
        };

        Future<MinutesResultDto> future = executorService.submit(task);
        jobFutures.put(jobId, future);

        logThreadPoolMetrics();

        return AiAsyncSubmitResultDto.builder()
                .jobId(jobId)
                .status(AiAsyncStatus.SUBMITTED)
                .build();
    }

    /**
     * 내부 AI 생성 작업 상태를 조회하고 완료/실패 결과로 변환한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl.pollAiJob}이 저장된 {@code aiJobId}로 주기 호출한다.
     *
     * <p>
     * 책임/계약: Future가 실행 중이면 PROCESSING을 반환한다. 성공 완료 시 {@code MinutesResultDto}를 담고,
     * 실패 완료 시 사용자 안전 메시지를 {@code error}에 담는다.
     *
     * <p>
     * 데이터 흐름: jobId -> Future 조회 -> 완료 결과 또는 ExecutionException cause 분류 -> AiAsyncPollResultDto.
     *
     * <p>
     * 설명: {@link AiProviderException} cause는 {@link AiProviderFailure}를 포함한 FAILED 결과로 바뀐다.
     * 일반 예외는 기존 문자열 오류로 남아 provider 상세 저장 경로를 타지 않는다.
     *
     * @param aiJobId 제출 시 반환된 내부 AI jobId
     * @return 현재 상태, 완료 결과 또는 실패 정보를 담은 poll 결과
     */
    @Override
    public AiAsyncPollResultDto pollAsyncJob(String aiJobId) {
        if (aiJobId == null || aiJobId.isBlank()) {
            log.warn("AI poll requested with null or blank jobId");
            return buildFailedResult(null, "Job ID cannot be null or blank");
        }

        log.info("Polling AI job status. aiJobId={}", aiJobId);

        Future<MinutesResultDto> future = jobFutures.get(aiJobId);
        if (future == null) {
            log.warn("AI job not found for aiJobId={}", aiJobId);
            return buildFailedResult(aiJobId, "Job not found");
        }

        if (future.isCancelled()) {
            log.warn("AI job was cancelled for aiJobId={}", aiJobId);
            jobFutures.remove(aiJobId);
            return buildFailedResult(aiJobId, "Job was cancelled");
        }

        if (future.isDone()) {
            try {
                MinutesResultDto result = future.get();
                jobFutures.remove(aiJobId);
                log.info("AI job completed successfully. aiJobId={}, minutesId={}", aiJobId, result.getId());
                return buildCompletedResult(aiJobId, result);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("AI job interrupted. aiJobId={}", aiJobId, e);
                jobFutures.remove(aiJobId);
                return buildFailedResult(aiJobId, "Job was interrupted: " + e.getMessage());
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                log.error("AI job failed with exception. aiJobId={}", aiJobId, cause);
                jobFutures.remove(aiJobId);
                if (cause instanceof AiProviderException providerException) {
                    return buildFailedResult(aiJobId, providerException.getFailure());
                }
                return buildFailedResult(aiJobId, "Job failed: " + (cause != null ? cause.getMessage() : e.getMessage()));
            }
        }

        log.info("AI job is still processing. aiJobId={}", aiJobId);
        return AiAsyncPollResultDto.builder()
                .jobId(aiJobId)
                .status(AiAsyncStatus.PROCESSING)
                .build();
    }

    /**
     * 완료 또는 취소된 내부 Future를 주기적으로 제거한다.
     *
     * <p>
     * 호출자/맥락: Spring Scheduler가 5분마다 자동 호출한다.
     *
     * <p>
     * 부작용: {@code jobFutures} map에서 terminal Future를 제거하고 ThreadPool 지표를 로그로 남긴다.
     *
     * <p>
     * 설명: DB 상태는 변경하지 않는다.
     * pipeline의 영속 상태와 내부 실행 캐시 정리는 서로 다른 책임이다.
     */
    @Scheduled(fixedDelay = 300000)
    public void cleanupCompletedFutures() {
        log.info("Running scheduled cleanup of completed futures. Current size: {}", jobFutures.size());

        int removedCount = 0;
        for (java.util.Map.Entry<String, Future<MinutesResultDto>> entry : jobFutures.entrySet()) {
            Future<MinutesResultDto> future = entry.getValue();
            if (future.isDone() || future.isCancelled()) {
                jobFutures.remove(entry.getKey());
                removedCount++;
            }
        }

        if (removedCount > 0) {
            log.info("Cleaned up {} completed/cancelled futures. Remaining: {}", removedCount, jobFutures.size());
        }

        logThreadPoolMetrics();
    }

    /**
     * 내부 ThreadPool 실행 지표를 일반 로그에 남긴다.
     *
     * <p>
     * 설명: active thread, queue size, completed task count만 기록한다.
     * prompt 본문이나 provider 응답 원문은 이 로그에 포함하지 않는다.
     */
    private void logThreadPoolMetrics() {
        if (executorService instanceof ThreadPoolExecutor executor) {
            log.info("ThreadPool metrics - Active: {}, Queue: {}, Completed: {}",
                    executor.getActiveCount(),
                    executor.getQueue().size(),
                    executor.getCompletedTaskCount());
        }
    }

    /**
     * 완료된 AI 작업 결과 DTO를 구성한다.
     *
     * <p>
     * 설명: 이 DTO는 pipeline service가 minutesId 저장과 성공 상태 전환에 사용한다.
     *
     * @param jobId 내부 AI jobId
     * @param result 생성된 회의록 결과
     * @return COMPLETED 상태와 결과를 담은 poll DTO
     */
    private AiAsyncPollResultDto buildCompletedResult(String jobId, MinutesResultDto result) {
        return AiAsyncPollResultDto.builder()
                .jobId(jobId)
                .status(AiAsyncStatus.COMPLETED)
                .result(result)
                .build();
    }

    /**
     * 일반 문자열 오류를 담은 실패 poll 결과를 구성한다.
     *
     * <p>
     * 설명: jobId 누락, 취소, provider로 분류되지 않은 예외에 사용한다.
     * 이 경로는 DB의 provider 상세 컬럼을 채우지 않는다.
     *
     * @param jobId 내부 AI jobId
     * @param errorMessage 실패 원인 문자열
     * @return FAILED 상태와 문자열 오류를 담은 poll DTO
     */
    private AiAsyncPollResultDto buildFailedResult(String jobId, String errorMessage) {
        return AiAsyncPollResultDto.builder()
                .jobId(jobId)
                .status(AiAsyncStatus.FAILED)
                .error(errorMessage)
                .build();
    }

    /**
     * provider 구조화 실패를 담은 실패 poll 결과를 구성한다.
     *
     * <p>
     * 호출자/맥락: background AI task가 {@link AiProviderException}으로 완료 실패했을 때 호출한다.
     *
     * <p>
     * 책임/계약: {@code error}에는 사용자 안전 메시지만 담고, 개발자 상세와 metadata는
     * {@code providerFailure}에 그대로 보존해 pipeline persistence로 전달한다.
     *
     * <p>
     * 설명: 이 분리가 없으면 Google quota JSON이 사용자 API와 메일에 노출될 수 있다.
     * public 화면은 {@code error}만 표시하고 DB/전용 로그는 {@code providerFailure}를 사용한다.
     *
     * @param jobId 내부 AI jobId
     * @param providerFailure 구조화된 provider 실패 정보
     * @return FAILED 상태와 provider failure를 담은 poll DTO
     */
    private AiAsyncPollResultDto buildFailedResult(String jobId, AiProviderFailure providerFailure) {
        return AiAsyncPollResultDto.builder()
                .jobId(jobId)
                .status(AiAsyncStatus.FAILED)
                .error(providerFailure.getUserMessage())
                .providerFailure(providerFailure)
                .build();
    }
}
