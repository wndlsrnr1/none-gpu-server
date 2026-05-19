package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.ScheduleUpdateRequestDto;

import java.time.LocalDateTime;

/**
 * Request DTO for updating a schedule item.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleUpdateRequest {

    @Schema(description = "일정 ID (신규 생성 시 null) / Schedule ID (null for new creation)", example = "1")
    private Long id;

    @Schema(description = "일정 이름/내용 / Schedule name or description", example = "보고서 작성")
    @Size(max = 255)
    private String name;

    @Schema(description = "발화자 / Speaker", example = "김철수")
    @Size(max = 255)
    private String speaker;

    @Schema(description = "담당자 / Assignee", example = "이영희")
    @Size(max = 255)
    private String assignee;

    @Schema(description = "마감 기한 / Due date", example = "2023-12-31T18:00:00")
    private LocalDateTime dueAt;

    @Schema(description = "원문 텍스트 / Origin text", example = "제가 다음 주까지 보고서를 작성하겠습니다.")
    private String originText;

    /**
     * Converts to Service DTO.
     */
    public ScheduleUpdateRequestDto toDto() {
        return ScheduleUpdateRequestDto.builder()
                .id(id)
                .name(name)
                .speaker(speaker)
                .assignee(assignee)
                .dueAt(dueAt)
                .originText(originText)
                .build();
    }
}
