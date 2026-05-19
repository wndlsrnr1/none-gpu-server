package meetings.minutes.service.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

/**
 * 비동기 회의록 생성 요청을 위한 서비스 DTO.
 *
 * <p>
 * 맥락: 컨트롤러에서 받은 비동기 생성 요청을 서비스 계층의 파이프라인으로 전달할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>생성 대상 세션 ID 및 적용할 템플릿 ID 보관</li>
 *   <li>시간 기반 추론을 위한 회의 일시 정보 보관</li>
 * </ul>
 */
@Getter
@Builder
@RequiredArgsConstructor
@Schema(description = "비동기 회의록 생성 요청 / Async minutes generation request")
public class MinutesAsyncRequestDto {

    /** Session ID to generate minutes for */
    @Schema(description = "세션 ID / Session ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private final Long sessionId;

    /** ID of the template to use */
    @Schema(description = "템플릿 ID / Template ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private final Long templateId;

    /** Meeting date and time for inference */
    @Schema(description = "회의 일시 / Meeting date and time", example = "2024-01-01T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private final LocalDateTime meetingDateTime;

    @Schema(description = "recovery source 우선 사용 여부 / Prefer recovery source", example = "false")
    private final boolean useRecoverySource;
}
