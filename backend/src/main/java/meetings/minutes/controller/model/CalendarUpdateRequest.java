package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.CalendarUpdateRequestDto;

import java.time.LocalDateTime;

/**
 * Request DTO for updating calendar (MinutesSchedule).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarUpdateRequest {

    @Schema(description = "일정 이름 / Schedule name", example = "Q3 리포트 검토")
    @Size(max = 255)
    private String name;

    @Schema(description = "마감 일시 / Due date and time", example = "2024-03-25T18:00:00")
    private LocalDateTime dueAt;

    @Schema(description = "담당자 / Assignee", example = "홍길동")
    @Size(max = 255)
    private String assignee;

    @Schema(description = "발언자 / Speaker", example = "김철수")
    @Size(max = 255)
    private String speaker;

    @Schema(description = "원본 텍스트 / Original utterance text", example = "다음 주까지 Q3 리포트를 검토해주세요")
    private String originText;

    /**
     * Converts to Service DTO.
     * 
     * @return CalendarUpdateRequestDto
     */
    public CalendarUpdateRequestDto toDto() {
        return CalendarUpdateRequestDto.builder()
                .name(name)
                .dueAt(dueAt)
                .assignee(assignee)
                .speaker(speaker)
                .originText(originText)
                .build();
    }
}
