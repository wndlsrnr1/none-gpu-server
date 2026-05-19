package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.MinutesAsyncRequestDto;

import java.time.LocalDateTime;

/**
 * Request DTO for starting an async minutes generation job.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비동기 회의록 생성 요청 / Async minutes generation request")
public class MinutesAsyncStartRequest {

    @NotNull
    @Schema(description = "세션 ID / Session ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long sessionId;

    @NotNull
    @Schema(description = "템플릿 ID / Template ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long templateId;

    @NotNull
    @Schema(description = "회의 일시 / Meeting date and time", example = "2024-01-01T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime meetingDateTime;

    /**
     * Converts to service DTO.
     *
     * @return MinutesAsyncRequestDto
     */
    public MinutesAsyncRequestDto toDto() {
        return MinutesAsyncRequestDto.builder()
                .sessionId(sessionId)
                .templateId(templateId)
                .meetingDateTime(meetingDateTime)
                .useRecoverySource(false)
                .build();
    }
}
