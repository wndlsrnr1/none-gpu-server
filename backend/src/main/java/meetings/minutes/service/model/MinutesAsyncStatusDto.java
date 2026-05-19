package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.minutes.entity.MinutesAsyncEmailStatus;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;

import java.util.List;

/**
 * 비동기 회의록 작업 상태를 서비스 계층에서 표현하는 DTO다.
 *
 * <p>
 * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl.getJobStatus}가 작업 엔티티와 선택적 회의록 결과를
 * 조합해 controller response로 넘길 때 사용한다.
 *
 * <p>
 * 책임/계약: 사용자에게 노출 가능한 {@code errorMessage}, {@code errorCode}, {@code retryAfterSeconds}만
 * controller 계층으로 전달한다. 개발자 전용 오류 메시지와 metadata는 포함하지 않는다.
 *
 * <p>
 * 설명: service 내부 모델이므로 엔티티를 controller에 직접 넘기지 않는다.
 * 실패 원인 조회 범위는 public status API 계약에 맞춰 제한한다.
 */
@Getter
@Builder
public class MinutesAsyncStatusDto {

    private Long jobId;
    private MinutesAsyncJobStatus status;
    private MinutesAsyncJobStatus sttStatus;
    private MinutesAsyncJobStatus minutesStatus;
    private Long sessionId;
    private Long minutesId;
    private MinutesResultDto result;
    private String errorMessage;

    /**
     * 사용자 응답에 포함 가능한 구조화 오류 코드다.
     *
     * <p>
     * 설명: provider 상세 메시지 대신 enum 이름 문자열만 전달한다.
     */
    private String errorCode;

    /**
     * 사용자에게 안내할 수 있는 권장 재시도 대기 시간(초)이다.
     *
     * <p>
     * 설명: provider가 값을 주지 않거나 일반 실패이면 null이다.
     */
    private Integer retryAfterSeconds;
    private MinutesAsyncEmailStatus emailStatus;
    private Integer emailRequestedCount;
    private Integer emailSentCount;
    private Integer emailFailedCount;
    private List<String> emailFailedRecipients;
    private String emailErrorMessage;

    /**
     * 작업 엔티티만으로 상태 DTO를 생성한다.
     *
     * <p>
     * 호출자/맥락: 작업이 아직 완료되지 않았거나 결과 본문이 필요 없는 상태 조회에서 사용한다.
     *
     * <p>
     * 설명: 결과 DTO는 null로 둔다.
     * 오류 필드는 엔티티의 사용자 노출 가능 필드만 복사한다.
     *
     * @param job 비동기 회의록 작업 엔티티
     * @return 결과 본문이 없는 상태 DTO
     */
    public static MinutesAsyncStatusDto of(MinutesAsyncJob job) {
        return of(job, null);
    }

    /**
     * 작업 엔티티와 회의록 결과를 함께 담은 상태 DTO를 생성한다.
     *
     * <p>
     * 호출자/맥락: 작업이 SUCCEEDED이고 minutesId로 결과 조회가 성공했을 때 사용한다.
     *
     * <p>
     * 설명: 개발자 전용 오류 컬럼은 복사하지 않는다.
     * 완료 응답이라도 기존 오류가 남지 않도록 성공 확정 시 entity에서 오류 필드가 지워진다.
     *
     * @param job 비동기 회의록 작업 엔티티
     * @param result 완료된 회의록 결과, 완료 전이면 null
     * @return 상태와 선택적 결과를 담은 DTO
     */
    public static MinutesAsyncStatusDto of(MinutesAsyncJob job, MinutesResultDto result) {
        return MinutesAsyncStatusDto.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .sttStatus(job.getSttStatus())
                .minutesStatus(job.getMinutesStatus())
                .sessionId(job.getSessionId())
                .minutesId(job.getMinutesId())
                .result(result)
                .errorMessage(job.getErrorMessage())
                .errorCode(job.getErrorCode())
                .retryAfterSeconds(job.getRetryAfterSeconds())
                .emailStatus(job.getEmailStatus())
                .emailRequestedCount(job.getEmailRequestedCount())
                .emailSentCount(job.getEmailSentCount())
                .emailFailedCount(job.getEmailFailedCount())
                .emailFailedRecipients(job.getEmailFailedRecipients())
                .emailErrorMessage(job.getEmailErrorMessage())
                .build();
    }

    /**
     * 결과 본문 조회 실패를 상태 DTO로 표현한다.
     *
     * <p>
     * 호출자/맥락: job은 SUCCEEDED이지만 minutes result 조회가 예외를 낸 경우 service가 사용한다.
     *
     * <p>
     * 설명: 이 실패는 provider 실패가 아니라 결과 fetch 실패다.
     * 기존 job의 provider errorCode/retryAfterSeconds가 있으면 그대로 보존하지만 개발자 상세는 노출하지 않는다.
     *
     * @param job 비동기 회의록 작업 엔티티
     * @param errorMessage 사용자 응답에 담을 결과 조회 실패 메시지
     * @return 실패 상태로 표현한 상태 DTO
     */
    public static MinutesAsyncStatusDto ofResultFetchFailure(MinutesAsyncJob job, String errorMessage) {
        return MinutesAsyncStatusDto.builder()
                .jobId(job.getId())
                .status(MinutesAsyncJobStatus.FAILED)
                .sttStatus(job.getSttStatus())
                .minutesStatus(MinutesAsyncJobStatus.FAILED)
                .sessionId(job.getSessionId())
                .minutesId(job.getMinutesId())
                .errorMessage(errorMessage)
                .errorCode(job.getErrorCode())
                .retryAfterSeconds(job.getRetryAfterSeconds())
                .emailStatus(job.getEmailStatus())
                .emailRequestedCount(job.getEmailRequestedCount())
                .emailSentCount(job.getEmailSentCount())
                .emailFailedCount(job.getEmailFailedCount())
                .emailFailedRecipients(job.getEmailFailedRecipients())
                .emailErrorMessage(job.getEmailErrorMessage())
                .build();
    }
}
