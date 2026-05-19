package meetings.minutes.controller.model;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.MinutesGenerationRequestDto;

import java.time.LocalDateTime;

/**
 * Request DTO for generating meeting minutes via HTTP request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesGenerateRequest {

    @NotNull
    private Long sessionId;

    @NotNull
    private Long templateId;

    private LocalDateTime meetingDateTime;

    /**
     * Converts to Service DTO.
     *
     * @return MinutesGenerationRequestDto
     */
    public MinutesGenerationRequestDto toDto() {
        return MinutesGenerationRequestDto.builder()
                .sessionId(sessionId)
                .templateId(templateId)
                .meetingDateTime(meetingDateTime != null ? meetingDateTime : LocalDateTime.now())
                .build();
    }
}
