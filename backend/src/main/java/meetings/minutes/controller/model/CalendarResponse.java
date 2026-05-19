package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.CalendarDto;

import java.time.LocalDateTime;

/**
 * Response DTO for calendar detail view.
 * 
 * <p>
 * This DTO represents complete calendar information for detail views.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarResponse {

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

    @Schema(description = "원본 텍스트 / Original utterance text", example = "다음 주까지 Q3 리포트를 검토해주세요")
    private String originText;

    @Schema(description = "발언 일시 / Utterance timestamp", example = "2024-03-20T10:15:00")
    private LocalDateTime utteredAt;

    @Schema(description = "생성 일시 / Creation timestamp", example = "2024-03-20T11:30:00")
    private LocalDateTime createdAt;

    /**
     * Creates a CalendarResponse from a service DTO.
     * 
     * @param dto Service DTO containing calendar information
     * @return CalendarResponse instance
     */
    public static CalendarResponse of(CalendarDto dto) {
        return CalendarResponse.builder()
                .id(dto.getId())
                .minutesId(dto.getMinutesId())
                .minutesTitle(dto.getMinutesTitle())
                .name(dto.getName())
                .assignee(dto.getAssignee())
                .speaker(dto.getSpeaker())
                .dueAt(dto.getDueAt())
                .originText(dto.getOriginText())
                .utteredAt(dto.getUtteredAt())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}
