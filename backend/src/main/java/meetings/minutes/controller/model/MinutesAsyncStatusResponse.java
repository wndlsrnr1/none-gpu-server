package meetings.minutes.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.entity.MinutesAsyncEmailStatus;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.service.model.MinutesAsyncStatusDto;

import java.util.List;

/**
 * 비동기 회의록 작업 상태 응답 DTO이다.
 *
 * <p>
 * 호출자/맥락: `MinutesAsyncController.getJobStatus`가 클라이언트 polling 응답을 구성할 때 사용한다.
 * 작업 완료 시에는 `result` 필드로 회의록 본문 요약을 함께 내려준다.
 *
 * <p>
 * 데이터 흐름: MinutesAsyncJob(+MinutesResponse) -> MinutesAsyncStatusResponse -> JSON
 *
 * <p>
 * 책임/계약: 실패 응답의 {@code errorMessage}는 사용자 안전 메시지만 담는다.
 * 개발자 전용 provider message와 metadata는 controller 응답에 포함하지 않는다.
 *
 * <p>
 * 아주 친절한 설명: 이 DTO 하나로 "진행 상태"와 "완료 결과"를 함께 표현한다.
 * 그래서 프론트는 상태 API 한 번만 호출해도 완료 여부와 결과 표시를 처리할 수 있다.
 * 오류 상세가 필요하면 서버 DB와 전용 로그를 확인한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비동기 회의록 생성 상태 응답 / Async minutes generation status response")
public class MinutesAsyncStatusResponse {

    @Schema(description = "작업 ID / Job ID", example = "123", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long jobId;

    @Schema(description = "작업 상태 / Job Status", example = "SUCCEEDED", requiredMode = Schema.RequiredMode.REQUIRED)
    private MinutesAsyncJobStatus status;

    @Schema(description = "STT 단계 상태 / STT stage status", example = "RUNNING")
    private MinutesAsyncJobStatus sttStatus;

    @Schema(description = "회의록 생성 단계 상태 / Minutes stage status", example = "PENDING")
    private MinutesAsyncJobStatus minutesStatus;

    @Schema(description = "현재 단계 / Current stage", example = "STT_IN_PROGRESS")
    private MinutesAsyncStage stage;

    @Schema(description = "진행 단계 번호 / Progress step number", example = "3")
    private Integer progressStep;

    @Schema(description = "실패 단계 / Failed stage", example = "STT")
    private MinutesAsyncFailedStage failedStage;

    @Schema(description = "세션 ID / Session ID", example = "55")
    private Long sessionId;

    @Schema(description = "생성된 회의록 ID (완료 시) / Created Minutes ID (if completed)", example = "456")
    private Long minutesId;

    @Schema(description = "생성된 회의록 결과 (완료 시) / Created minutes result (if completed)")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private MinutesResponse result;

    @Schema(description = "사용자에게 노출 가능한 안전한 에러 메시지 (실패 시) / User-safe error message (if failed)",
            example = "Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요.")
    private String errorMessage;

    @Schema(description = "사용자 응답에 포함 가능한 구조화 오류 코드 (실패 시) / User-visible structured error code (if failed)",
            example = "GOOGLE_GEMINI_QUOTA_EXHAUSTED")
    private String errorCode;

    @Schema(description = "provider가 제안한 권장 재시도 대기 시간(초) / Suggested retry delay in seconds", example = "47")
    private Integer retryAfterSeconds;

    @Schema(description = "자동 문서 이메일 발송 상태 / Automatic document email status", example = "SENT")
    private MinutesAsyncEmailStatus emailStatus;

    @Schema(description = "자동 이메일 발송 대상 수 / Automatic email requested count", example = "2")
    private Integer emailRequestedCount;

    @Schema(description = "자동 이메일 발송 성공 수 / Automatic email sent count", example = "2")
    private Integer emailSentCount;

    @Schema(description = "자동 이메일 발송 실패 수 / Automatic email failed count", example = "0")
    private Integer emailFailedCount;

    @Schema(description = "자동 이메일 발송 실패 수신자 / Automatic email failed recipients")
    private List<String> emailFailedRecipients;

    @Schema(description = "자동 이메일 발송 오류 메시지 / Automatic email error message", example = "EMAIL_SEND_FAILED")
    private String emailErrorMessage;

    /**
     * 작업 엔티티만으로 상태 응답을 생성한다.
     *
     * <p>
     * 사용 시점/목적: RUNNING/FAILED 등 결과 본문이 필요 없는 상태 응답을 구성할 때 사용한다.
     *
     * @param job 비동기 작업 엔티티
     * @return 결과 본문(`result`)이 비어 있는 상태 응답 DTO
     */
    public static MinutesAsyncStatusResponse of(MinutesAsyncJob job) {
        return of(job, null);
    }

    /**
     * 작업 엔티티와 회의록 결과를 함께 포함한 상태 응답을 생성한다.
     *
     * <p>
     * 사용 시점/목적: SUCCEEDED 상태에서 `minutesId`와 `result`를 동시 제공할 때 사용한다.
     *
     * <p>
     * 아주 친절한 설명: `result`는 완료된 경우에만 채워지며, 그 외에는 null이다.
     * 호출부가 상태값과 함께 넘겨주면 응답 포맷을 일관되게 유지할 수 있다.
     *
     * @param job 비동기 작업 엔티티
     * @param result 완료된 회의록 결과 DTO (완료 전에는 null)
     * @return 상태/결과 필드를 포함한 응답 DTO
     */
    public static MinutesAsyncStatusResponse of(MinutesAsyncJob job, MinutesResponse result) {
        MinutesAsyncFailedStage failedStage = resolveFailedStage(job.getStatus(), job.getSttStatus(), job.getMinutesStatus());
        MinutesAsyncStage stage = resolveStage(job.getStatus(), job.getSttStatus(), job.getMinutesStatus(), job.getEmailStatus());

        return MinutesAsyncStatusResponse.builder()
                .jobId(job.getId())
                .status(job.getStatus())
                .sttStatus(job.getSttStatus())
                .minutesStatus(job.getMinutesStatus())
                .stage(stage)
                .progressStep(resolveProgressStep(stage, failedStage))
                .failedStage(failedStage)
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
     * 완료된 작업의 결과 조회 실패를 사용자 응답 DTO로 변환한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncController}가 service DTO 대신 entity 기반 fallback 응답을 만들 때 사용한다.
     *
     * <p>
     * 책임/계약: {@code errorMessage}는 사용자에게 보여도 되는 문구만 받아야 한다.
     * 개발자 전용 오류 상세나 provider 원문은 이 응답에 포함하지 않는다.
     *
     * <p>
     * 설명: 이 실패는 Gemini 생성 실패가 아니라 완료 결과를 가져오는 과정의 실패 표현이다.
     * 진행 단계는 Minutes 실패로 내려 프론트가 실패 UI를 표시하게 한다.
     *
     * @param job 비동기 회의록 작업 엔티티
     * @param errorMessage 사용자 응답에 담을 결과 조회 실패 메시지
     * @return 실패 상태 응답 DTO
     */
    public static MinutesAsyncStatusResponse ofResultFetchFailure(MinutesAsyncJob job, String errorMessage) {
        return MinutesAsyncStatusResponse.builder()
                .jobId(job.getId())
                .status(MinutesAsyncJobStatus.FAILED)
                .sttStatus(job.getSttStatus())
                .minutesStatus(MinutesAsyncJobStatus.FAILED)
                .stage(MinutesAsyncStage.FAILED)
                .progressStep(4)
                .failedStage(MinutesAsyncFailedStage.MINUTES)
                .sessionId(job.getSessionId())
                .minutesId(job.getMinutesId())
                .result(null)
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

    /**
     * 서비스 계층 상태 DTO를 controller 응답 DTO로 변환한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncController.getJobStatus}가 회사 접근 검증을 마친 service 결과를
     * JSON 응답으로 감쌀 때 호출한다.
     *
     * <p>
     * 책임/계약: DTO에 포함된 사용자 안전 오류 메시지, 오류 코드, retry-after만 그대로 노출한다.
     * {@code developerErrorMessage}, {@code errorMetadata}, provider 원문 JSON은 응답 모델에 존재하지 않는다.
     *
     * <p>
     * 설명: React는 이 응답의 {@code errorMessage}를 오류 모달에 표시한다.
     * {@code retryAfterSeconds}가 있으면 사용자 재시도 안내에만 사용한다.
     *
     * @param dto 서비스 계층 비동기 상태 DTO
     * @return 상태 API 응답 DTO
     */
    public static MinutesAsyncStatusResponse of(MinutesAsyncStatusDto dto) {
        MinutesResponse minutesResponse = dto.getResult() == null ? null : MinutesResponse.of(dto.getResult());
        MinutesAsyncFailedStage failedStage = resolveFailedStage(dto.getStatus(), dto.getSttStatus(), dto.getMinutesStatus());
        MinutesAsyncStage stage = resolveStage(dto.getStatus(), dto.getSttStatus(), dto.getMinutesStatus(), dto.getEmailStatus());

        return MinutesAsyncStatusResponse.builder()
                .jobId(dto.getJobId())
                .status(dto.getStatus())
                .sttStatus(dto.getSttStatus())
                .minutesStatus(dto.getMinutesStatus())
                .stage(stage)
                .progressStep(resolveProgressStep(stage, failedStage))
                .failedStage(failedStage)
                .sessionId(dto.getSessionId())
                .minutesId(dto.getMinutesId())
                .result(minutesResponse)
                .errorMessage(dto.getErrorMessage())
                .errorCode(dto.getErrorCode())
                .retryAfterSeconds(dto.getRetryAfterSeconds())
                .emailStatus(dto.getEmailStatus())
                .emailRequestedCount(dto.getEmailRequestedCount())
                .emailSentCount(dto.getEmailSentCount())
                .emailFailedCount(dto.getEmailFailedCount())
                .emailFailedRecipients(dto.getEmailFailedRecipients())
                .emailErrorMessage(dto.getEmailErrorMessage())
                .build();
    }

    private static MinutesAsyncFailedStage resolveFailedStage(MinutesAsyncJobStatus status,
                                                              MinutesAsyncJobStatus sttStatus,
                                                              MinutesAsyncJobStatus minutesStatus) {
        if (status != MinutesAsyncJobStatus.FAILED) {
            return null;
        }

        if (minutesStatus == MinutesAsyncJobStatus.FAILED) {
            return MinutesAsyncFailedStage.MINUTES;
        }
        if (sttStatus == MinutesAsyncJobStatus.FAILED) {
            return MinutesAsyncFailedStage.STT;
        }
        if (sttStatus == MinutesAsyncJobStatus.SUCCEEDED) {
            return MinutesAsyncFailedStage.MINUTES;
        }
        return MinutesAsyncFailedStage.STT;
    }

    private static MinutesAsyncStage resolveStage(MinutesAsyncJobStatus status,
                                                  MinutesAsyncJobStatus sttStatus,
                                                  MinutesAsyncJobStatus minutesStatus,
                                                  MinutesAsyncEmailStatus emailStatus) {
        if (emailStatus == MinutesAsyncEmailStatus.RUNNING) {
            return MinutesAsyncStage.EMAIL_IN_PROGRESS;
        }
        if (status == MinutesAsyncJobStatus.SUCCEEDED) {
            return MinutesAsyncStage.COMPLETED;
        }
        if (status == MinutesAsyncJobStatus.FAILED) {
            return MinutesAsyncStage.FAILED;
        }
        if (status == MinutesAsyncJobStatus.RUNNING
                && sttStatus == MinutesAsyncJobStatus.SUCCEEDED
                && minutesStatus == MinutesAsyncJobStatus.RUNNING) {
            return MinutesAsyncStage.MINUTES_IN_PROGRESS;
        }
        return MinutesAsyncStage.STT_IN_PROGRESS;
    }

    private static Integer resolveProgressStep(MinutesAsyncStage stage, MinutesAsyncFailedStage failedStage) {
        if (stage == MinutesAsyncStage.COMPLETED) {
            return 5;
        }
        if (stage == MinutesAsyncStage.EMAIL_IN_PROGRESS) {
            return 4;
        }
        if (stage == MinutesAsyncStage.MINUTES_IN_PROGRESS) {
            return 3;
        }
        if (stage == MinutesAsyncStage.FAILED && failedStage == MinutesAsyncFailedStage.MINUTES) {
            return 3;
        }
        return 2;
    }
}
