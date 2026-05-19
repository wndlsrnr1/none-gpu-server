package meetings.minutes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.AiAsyncStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 비동기 회의록 생성 작업을 추적하기 위한 엔티티.
 *
 * <p>
 * 맥락: Minutes 도메인 내에서 STT 변환 및 AI 요약 생성과 같은 장시간 소요되는 작업의 진행 상태를 관리한다.
 * 서비스 계층에서 비동기 파이프라인의 각 단계(STT, 요약 생성)별 상태를 기록하고 오류 발생 시 메시지를 저장한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>전체 작업 및 세부 단계(STT, Minutes)별 진행 상태(PENDING, RUNNING, SUCCEEDED, FAILED) 저장</li>
 *   <li>작업 대상 세션 및 적용 템플릿 정보 유지</li>
 *   <li>생성된 회의록 ID 연결 및 실패 시 사용자/개발자 오류 정보 분리 보관</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: MinutesAsyncPipelineService -> MinutesAsyncJob (상태 갱신) -> DB
 *
 * <p>
 * 부작용: JPA Auditing을 통한 생성/수정 시간 자동 기록
 *
 * <p>
 * 아주 친절한 설명: 이 엔티티는 비동기 파이프라인의 "진행판" 역할을 한다.
 * STT 단계와 Minutes 단계를 분리해 저장하므로 어디서 실패했는지 빠르게 파악할 수 있다.
 * provider 실패는 사용자 메시지와 개발자 상세를 분리해 저장한다.
 * terminal 상태가 되면 이후 상태 변경은 차단되어 중복 처리 위험을 줄인다.
 */
@Entity
@Table(name = "minutes_async_jobs", indexes = {
        @Index(name = "idx_job_session", columnList = "session_id"),
        @Index(name = "idx_job_status", columnList = "status")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MinutesAsyncJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "template_id", nullable = true)
    private Long templateId;

    @Column(name = "meeting_date_time", nullable = true)
    private LocalDateTime meetingDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MinutesAsyncJobStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "stt_status", nullable = false, length = 20)
    private MinutesAsyncJobStatus sttStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "minutes_status", nullable = false, length = 20)
    private MinutesAsyncJobStatus minutesStatus;

    @Column(name = "minutes_id", nullable = true)
    private Long minutesId;

    @Column(name = "external_job_id", length = 100)
    private String externalJobId;

    @Column(name = "stt_provider_status", length = 50)
    private String sttProviderStatus;

    @Column(name = "next_poll_at")
    private LocalDateTime nextPollAt;

    @Column(name = "poll_attempts", nullable = false)
    private Integer pollAttempts = 0;

    @Column(name = "ai_job_id", length = 100)
    private String aiJobId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_status", length = 50)
    private AiAsyncStatus aiStatus;

    @Column(name = "ai_next_poll_at")
    private LocalDateTime aiNextPollAt;

    @Column(name = "ai_poll_attempts", nullable = false)
    private Integer aiPollAttempts = 0;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "notification_sent_at")
    private LocalDateTime notificationSentAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_status", nullable = false, length = 30)
    private MinutesAsyncEmailStatus emailStatus = MinutesAsyncEmailStatus.NOT_REQUESTED;

    @Column(name = "email_requested_count", nullable = false)
    private Integer emailRequestedCount = 0;

    @Column(name = "email_sent_count", nullable = false)
    private Integer emailSentCount = 0;

    @Column(name = "email_failed_count", nullable = false)
    private Integer emailFailedCount = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "email_failed_recipients", columnDefinition = "JSON")
    private List<String> emailFailedRecipients = new ArrayList<>();

    @Column(name = "email_error_message", columnDefinition = "TEXT")
    private String emailErrorMessage;

    @Column(name = "email_sent_at")
    private LocalDateTime emailSentAt;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version = 0;

    @Column(name = "error_message", nullable = true, columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * 사용자 응답과 운영 검색에 쓰는 표준 provider 오류 코드다.
     *
     * <p>
     * 설명: 예를 들어 {@code GOOGLE_GEMINI_QUOTA_EXHAUSTED}가 저장된다.
     * 일반 STT/timeout 문자열 실패에서는 null일 수 있다.
     */
    @Column(name = "error_code", length = 80)
    private String errorCode;

    /**
     * 개발자 전용 상세 오류 메시지다.
     *
     * <p>
     * 설명: provider quota metric 같은 진단 문구를 보존한다.
     * public status API와 실패 메일에는 노출하지 않는다.
     */
    @Column(name = "developer_error_message", columnDefinition = "MEDIUMTEXT")
    private String developerErrorMessage;

    /**
     * provider 실패의 구조화 metadata JSON이다.
     *
     * <p>
     * 설명: provider/model/status/quotaViolations 같은 값만 저장한다.
     * prompt 본문, API key, provider 원문 전체는 저장 대상이 아니다.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "error_metadata", columnDefinition = "JSON")
    private Map<String, Object> errorMetadata = new LinkedHashMap<>();

    /**
     * provider가 제안한 재시도 대기 시간(초)이다.
     *
     * <p>
     * 설명: status API와 React 오류 안내에 전달될 수 있다.
     * provider가 값을 주지 않으면 null로 유지한다.
     */
    @Column(name = "retry_after_seconds")
    private Integer retryAfterSeconds;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public MinutesAsyncJob(Long sessionId, Long templateId, LocalDateTime meetingDateTime,
                           MinutesAsyncJobStatus status, MinutesAsyncJobStatus sttStatus,
                           MinutesAsyncJobStatus minutesStatus, LocalDateTime nextPollAt,
                           Integer pollAttempts, LocalDateTime startedAt,
                           String aiJobId, AiAsyncStatus aiStatus,
                           LocalDateTime aiNextPollAt, Integer aiPollAttempts) {
        this.sessionId = sessionId;
        this.templateId = templateId;
        this.meetingDateTime = meetingDateTime;
        this.status = status;
        this.sttStatus = sttStatus;
        this.minutesStatus = minutesStatus;
        this.nextPollAt = nextPollAt;
        this.pollAttempts = pollAttempts != null ? pollAttempts : 0;
        this.startedAt = startedAt;
        this.aiJobId = aiJobId;
        this.aiStatus = aiStatus;
        this.aiNextPollAt = aiNextPollAt;
        this.aiPollAttempts = aiPollAttempts != null ? aiPollAttempts : 0;
    }

    /**
     * 전체 작업 상태를 갱신한다.
     *
     * <p>
     * 계약 정보: 이미 terminal 상태(SUCCEEDED/FAILED)인 경우 상태를 변경하지 않고 `false`를 반환한다.
     * 새 상태가 terminal이면 `completedAt`을 현재 시각으로 기록한다.
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 마지막 확정 상태를 보호한다.
     * 한 번 완료/실패가 되면 이후 재시도 코드가 실수로 덮어쓰지 못하게 막는다.
     *
     * @param status 변경할 전체 작업 상태
     * @return 상태 변경 성공 여부
     */
    public boolean updateStatus(MinutesAsyncJobStatus status) {
        if (isTerminalStatus(this.status)) {
            return false;
        }
        this.status = status;
        if (isTerminalStatus(status)) {
            this.completedAt = LocalDateTime.now();
        }
        return true;
    }

    /**
     * STT 단계 상태를 갱신한다.
     *
     * <p>
     * 계약 정보: STT 단계가 이미 terminal이면 변경하지 않고 `false`를 반환한다.
     *
     * <p>
     * 아주 친절한 설명: STT 단계는 한 번 성공/실패가 확정되면 다시 되돌리지 않는다.
     *
     * @param sttStatus STT 단계 상태
     * @return 상태 변경 성공 여부
     */
    public boolean updateSttStatus(MinutesAsyncJobStatus sttStatus) {
        if (isTerminalStatus(this.sttStatus)) {
            return false;
        }
        this.sttStatus = sttStatus;
        return true;
    }

    /**
     * Minutes 생성 단계 상태를 갱신한다.
     *
     * <p>
     * 계약 정보: Minutes 단계가 이미 terminal이면 변경하지 않고 `false`를 반환한다.
     *
     * <p>
     * 아주 친절한 설명: Minutes 단계도 STT 단계와 동일하게 terminal 이후 재진입을 막는다.
     *
     * @param minutesStatus Minutes 단계 상태
     * @return 상태 변경 성공 여부
     */
    public boolean updateMinutesStatus(MinutesAsyncJobStatus minutesStatus) {
        if (isTerminalStatus(this.minutesStatus)) {
            return false;
        }
        this.minutesStatus = minutesStatus;
        return true;
    }

    /**
     * 생성된 회의록 ID를 연결한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 성공 확정 시 이 ID로 실제 회의록 상세 조회가 가능해진다.
     *
     * @param minutesId 생성 완료된 회의록 ID
     */
    public void setMinutesId(Long minutesId) {
        this.minutesId = minutesId;
    }

    /**
     * 사용자에게 노출 가능한 실패 메시지를 설정한다.
     *
     * <p>
     * 호출자/맥락: pipeline service가 일반 실패 또는 provider 실패를 FAILED 상태로 확정할 때 호출한다.
     *
     * <p>
     * 책임/계약: 이 값은 status API, React 오류 모달, 실패 메일에서 그대로 사용될 수 있다.
     * provider 원문 JSON, API key, prompt 본문, quota 상세 원문을 넣지 않는다.
     *
     * <p>
     * 아주 친절한 설명: 개발자가 볼 상세 원인은 별도 필드에 저장한다.
     * 사용자가 보는 문구는 짧고 안전해야 한다.
     * 반환값: 반환값 없음
     *
     * @param errorMessage 사용자 안내용 실패 메시지
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * 표준화된 provider 오류 코드를 설정한다.
     *
     * <p>
     * 설명: API 응답에는 이 코드와 retry 값만 추가로 노출한다.
     * 개발자 상세 메시지는 별도 필드에 둔다.
     *
     * @param errorCode 저장할 provider 오류 코드 이름
     */
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    /**
     * 개발자 전용 오류 메시지를 설정한다.
     *
     * <p>
     * 설명: Google quota metric 등 운영자가 원인을 찾는 문구를 저장한다.
     * 사용자 API와 메일은 이 필드를 읽지 않는다.
     *
     * @param developerErrorMessage 개발자 전용 상세 오류 메시지
     */
    public void setDeveloperErrorMessage(String developerErrorMessage) {
        this.developerErrorMessage = developerErrorMessage;
    }

    /**
     * provider 실패 metadata를 JSON 컬럼에 저장할 값으로 교체한다.
     *
     * <p>
     * 설명: 전달받은 map은 복사해 보관한다.
     * null이면 빈 map으로 정규화해 이후 접근을 단순하게 한다.
     *
     * @param errorMetadata provider 실패의 구조화 metadata
     */
    public void setErrorMetadata(Map<String, Object> errorMetadata) {
        this.errorMetadata = errorMetadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(errorMetadata);
    }

    /**
     * provider 권장 재시도 대기 시간을 초 단위로 설정한다.
     *
     * <p>
     * 설명: React는 양수일 때만 재시도 안내 문구를 덧붙인다.
     * 값이 없으면 null을 유지한다.
     *
     * @param retryAfterSeconds 재시도 대기 시간(초)
     */
    public void setRetryAfterSeconds(Integer retryAfterSeconds) {
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /**
     * provider 구조화 실패의 개발자/운영 필드를 한 번에 설정한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl.markFailed(..., AiProviderFailure)}가
     * 사용자 메시지를 {@code errorMessage}에 저장한 뒤 호출한다.
     *
     * <p>
     * 설명: 이 메서드는 provider 상세 필드만 다룬다.
     * 사용자 안전 메시지는 {@link #setErrorMessage(String)}로 별도 저장한다.
     *
     * @param errorCode 표준 provider 오류 코드 이름
     * @param developerErrorMessage 개발자 전용 상세 오류 메시지
     * @param errorMetadata provider 실패 metadata
     * @param retryAfterSeconds 재시도 대기 시간(초)
     */
    public void setErrorDetails(String errorCode,
                                String developerErrorMessage,
                                Map<String, Object> errorMetadata,
                                Integer retryAfterSeconds) {
        setErrorCode(errorCode);
        setDeveloperErrorMessage(developerErrorMessage);
        setErrorMetadata(errorMetadata);
        setRetryAfterSeconds(retryAfterSeconds);
    }

    /**
     * 사용자/개발자 오류 필드를 모두 초기화한다.
     *
     * <p>
     * 호출자/맥락: 실패 후 재처리되거나 성공 상태로 확정될 때 이전 오류가 남지 않도록 호출한다.
     *
     * <p>
     * 설명: metadata는 null 대신 빈 map으로 되돌린다.
     * status API가 완료 응답에서 과거 실패 정보를 노출하지 않게 한다.
     */
    public void clearErrorDetails() {
        this.errorMessage = null;
        this.errorCode = null;
        this.developerErrorMessage = null;
        this.errorMetadata = new LinkedHashMap<>();
        this.retryAfterSeconds = null;
    }

    /**
     * 외부 STT 제공자 작업 ID를 저장한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: scheduler polling은 이 job ID를 기준으로 외부 상태를 조회한다.
     *
     * @param externalJobId 외부 async job ID
     */
    public void setExternalJobId(String externalJobId) {
        this.externalJobId = externalJobId;
    }

    /**
     * 외부 STT 제공자 상태 문자열을 저장한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: provider status 원문을 저장해 벤더 상태 추적에 사용한다.
     *
     * @param sttProviderStatus 외부 제공자 상태 값
     */
    public void setSttProviderStatus(String sttProviderStatus) {
        this.sttProviderStatus = sttProviderStatus;
    }

    /**
     * 다음 polling 예정 시각을 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: null이면 즉시 polling 대상에서 제외되거나 완료 상태로 간주되는 흐름과 결합된다.
     *
     * @param nextPollAt 다음 polling 예정 시각 (즉시 polling 필요 시 null)
     */
    public void setNextPollAt(LocalDateTime nextPollAt) {
        this.nextPollAt = nextPollAt;
    }

    /**
     * poll 시도 횟수를 1 증가시킨다.
     *
     * <p>
     * 아주 친절한 설명: scheduler가 한 번 poll할 때마다 누적 카운트가 올라간다.
     * 이 값은 timeout/최대 재시도 초과 판단에 사용된다.
     * 반환값: 반환값 없음
     */
    public void incrementPollAttempts() {
        this.pollAttempts = this.pollAttempts + 1;
    }

    /**
     * poll 시도 횟수를 명시 값으로 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: null 입력도 0으로 정규화해 null 체크 분기를 줄인다.
     *
     * @param pollAttempts 설정할 시도 횟수 (null이면 0으로 치환)
     */
    public void setPollAttempts(Integer pollAttempts) {
        this.pollAttempts = pollAttempts != null ? pollAttempts : 0;
    }

    /**
     * 외부 AI 제공자 작업 ID를 저장한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: AI polling은 이 job ID를 기준으로 외부 상태를 조회한다.
     *
     * @param aiJobId 외부 AI async job ID
     */
    public void setAiJobId(String aiJobId) {
        this.aiJobId = aiJobId;
    }

    /**
     * AI 단계 상태를 갱신한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * @param aiStatus AI 단계 상태
     */
    public void setAiStatus(AiAsyncStatus aiStatus) {
        this.aiStatus = aiStatus;
    }

    /**
     * 다음 AI polling 예정 시각을 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * @param aiNextPollAt 다음 AI polling 예정 시각
     */
    public void setAiNextPollAt(LocalDateTime aiNextPollAt) {
        this.aiNextPollAt = aiNextPollAt;
    }

    /**
     * AI poll 시도 횟수를 1 증가시킨다.
     *
     * <p>
     * 아주 친절한 설명: AI polling 시마다 카운트가 올라간다.
     * 반환값: 반환값 없음
     */
    public void incrementAiPollAttempts() {
        this.aiPollAttempts = this.aiPollAttempts + 1;
    }

    /**
     * AI poll 시도 횟수를 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * @param aiPollAttempts 설정할 AI 시도 횟수 (null이면 0으로 치환)
     */
    public void setAiPollAttempts(Integer aiPollAttempts) {
        this.aiPollAttempts = aiPollAttempts != null ? aiPollAttempts : 0;
    }

    /**
     * 작업 시작 시각을 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: timeout 판단은 이 시작 시각을 기준으로 계산된다.
     *
     * @param startedAt 작업 시작 시각
     */
    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    /**
     * 회의 일시를 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 회의 일시는 minutes 생성 요청 DTO를 만들 때 사용된다.
     *
     * @param meetingDateTime 회의 일시
     */
    public void setMeetingDateTime(LocalDateTime meetingDateTime) {
        this.meetingDateTime = meetingDateTime;
    }

    /**
     * 알림 발송 시각을 기록한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 이 값이 채워지면 중복 메일 발송 방지 로직이 동작한다.
     *
     * @param notificationSentAt 알림 발송 시각
     */
    public void setNotificationSentAt(LocalDateTime notificationSentAt) {
        this.notificationSentAt = notificationSentAt;
    }

    /**
     * 알림 발송 여부를 반환한다.
     *
     * <p>
     * 아주 친절한 설명: 성공/실패 어느 경로로 들어와도 알림은 한 번만 보내기 위해 이 값을 확인한다.
     *
     * @return `notificationSentAt`이 존재하면 true
     */
    public boolean isNotificationSent() {
        return this.notificationSentAt != null;
    }

    public void markEmailRunning(int requestedCount) {
        this.emailStatus = MinutesAsyncEmailStatus.RUNNING;
        this.emailRequestedCount = requestedCount;
        this.emailSentCount = 0;
        this.emailFailedCount = 0;
        this.emailFailedRecipients = new ArrayList<>();
        this.emailErrorMessage = null;
        this.emailSentAt = null;
    }

    public void markEmailSkipped() {
        this.emailStatus = MinutesAsyncEmailStatus.SKIPPED;
        this.emailRequestedCount = 0;
        this.emailSentCount = 0;
        this.emailFailedCount = 0;
        this.emailFailedRecipients = new ArrayList<>();
        this.emailErrorMessage = null;
        this.emailSentAt = LocalDateTime.now();
    }

    public void recordEmailResult(List<String> requestedRecipients,
                                  List<String> sentRecipients,
                                  List<String> failedRecipients) {
        List<String> requested = requestedRecipients == null ? List.of() : requestedRecipients;
        List<String> sent = sentRecipients == null ? List.of() : sentRecipients;
        List<String> failed = failedRecipients == null ? List.of() : failedRecipients;

        this.emailRequestedCount = requested.size();
        this.emailSentCount = sent.size();
        this.emailFailedCount = failed.size();
        this.emailFailedRecipients = new ArrayList<>(failed);
        this.emailSentAt = LocalDateTime.now();

        if (requested.isEmpty()) {
            this.emailStatus = MinutesAsyncEmailStatus.SKIPPED;
            this.emailErrorMessage = null;
            return;
        }
        if (failed.isEmpty()) {
            this.emailStatus = MinutesAsyncEmailStatus.SENT;
            this.emailErrorMessage = null;
            return;
        }
        if (sent.isEmpty()) {
            this.emailStatus = MinutesAsyncEmailStatus.FAILED;
            this.emailErrorMessage = "EMAIL_SEND_FAILED";
            return;
        }
        this.emailStatus = MinutesAsyncEmailStatus.PARTIAL_FAILED;
        this.emailErrorMessage = "EMAIL_PARTIAL_FAILED";
    }

    public void markEmailFailed(List<String> requestedRecipients, String errorMessage) {
        List<String> requested = requestedRecipients == null ? List.of() : requestedRecipients;

        this.emailStatus = requested.isEmpty() ? MinutesAsyncEmailStatus.SKIPPED : MinutesAsyncEmailStatus.FAILED;
        this.emailRequestedCount = requested.size();
        this.emailSentCount = 0;
        this.emailFailedCount = requested.size();
        this.emailFailedRecipients = new ArrayList<>(requested);
        this.emailErrorMessage = errorMessage;
        this.emailSentAt = LocalDateTime.now();
    }

    /**
     * 전체 작업이 terminal 상태인지 확인한다.
     *
     * <p>
     * 아주 친절한 설명: terminal이면 scheduler나 재시도 로직이 더 이상 상태를 바꾸지 않는다.
     *
     * @return 전체 상태가 SUCCEEDED/FAILED이면 true
     */
    public boolean isTerminalStatus() {
        return isTerminalStatus(this.status);
    }

    private boolean isTerminalStatus(MinutesAsyncJobStatus status) {
        return status == MinutesAsyncJobStatus.SUCCEEDED || status == MinutesAsyncJobStatus.FAILED;
    }
}
