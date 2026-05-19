package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.CalendarDto;

import java.time.LocalDateTime;

/**
 * Response DTO for calendar list view.
 * 
 * <p>
 * This DTO represents simplified calendar information suitable for list views.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarListResponse {

    @Schema(description = "일정 ID / Schedule ID", example = "1")
    private Long id;

    @Schema(description = "회의록 ID / Minutes ID", example = "10")
    private Long minutesId;

    @Schema(description = "회의록 제목 / Minutes title", example = "주간 업무 보고")
    private String minutesTitle;

    @Schema(description = "일정 이름 / Schedule name", example = "Q3 리포트 검토")
    private String name;

    @Schema(description = "담당자 / Assignee", example = "홍길동")
    private String assignee;

    @Schema(description = "발언자 / Speaker", example = "김철수")
    private String speaker;

    @Schema(description = "마감 일시 / Due date and time", example = "2024-03-25T18:00:00")
    private LocalDateTime dueAt;

    @Schema(description = "생성 일시 / Creation timestamp", example = "2024-03-20T11:30:00")
    private LocalDateTime createdAt;

    /**
     * Creates a CalendarListResponse from a service DTO.
     * 
     * @param dto Service DTO containing calendar information
     * @return CalendarListResponse instance
     */
    public static CalendarListResponse of(CalendarDto dto) {
        return CalendarListResponse.builder()
                .id(dto.getId())
                .minutesId(dto.getMinutesId())
                .minutesTitle(dto.getMinutesTitle())
                .name(dto.getName())
                .assignee(dto.getAssignee())
                .speaker(dto.getSpeaker())
                .dueAt(dto.getDueAt())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}
