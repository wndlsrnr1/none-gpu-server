package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.CalendarCreateRequestDto;

import java.time.LocalDateTime;

/**
 * Request DTO for creating calendar (MinutesSchedule).
 * 
 * <p>
 * This DTO is used to create a new schedule. The schedule can be linked to a
 * minutes document (when minutesId is provided) or created independently (when
 * minutesId is null).
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>minutesId: Optional, ID of the minutes document to link this schedule to.
 * If null, creates an independent schedule</li>
 * <li>departmentId: Optional, ID of the department this schedule belongs
 * to</li>
 * <li>name: Schedule name or description (required)</li>
 * <li>dueAt: Due date/time for the schedule (required)</li>
 * <li>assignee: Person responsible for executing the schedule (optional)</li>
 * <li>speaker: Person who made the utterance (optional)</li>
 * <li>originText: Original utterance text (optional)</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarCreateRequest {

    @Schema(description = "회의록 ID (선택) / Minutes ID (optional). If null, creates an independent schedule", example = "10")
    private Long minutesId;

    @Schema(description = "부서 ID (선택) / Department ID (optional)", example = "1")
    private Long departmentId;

    @Schema(description = "일정 이름 / Schedule name", example = "Q3 리포트 검토", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "일정 이름은 필수입니다 / Schedule name is required")
    @Size(max = 255, message = "일정 이름은 255자 이하여야 합니다 / Schedule name must be 255 characters or less")
    private String name;

    @Schema(description = "마감 일시 / Due date and time", example = "2024-03-25T18:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "마감 일시는 필수입니다 / Due date and time is required")
    private LocalDateTime dueAt;

    @Schema(description = "담당자 / Assignee", example = "홍길동")
    @Size(max = 255, message = "담당자는 255자 이하여야 합니다 / Assignee must be 255 characters or less")
    private String assignee;

    @Schema(description = "발언자 / Speaker", example = "김철수")
    @Size(max = 255, message = "발언자는 255자 이하여야 합니다 / Speaker must be 255 characters or less")
    private String speaker;

    @Schema(description = "원본 텍스트 / Original utterance text", example = "다음 주까지 Q3 리포트를 검토해주세요")
    private String originText;

    /**
     * Converts to Service DTO.
     * 
     * @return CalendarCreateRequestDto
     */
    public CalendarCreateRequestDto toDto() {
        return CalendarCreateRequestDto.builder()
                .minutesId(minutesId)
                .departmentId(departmentId)
                .name(name)
                .dueAt(dueAt)
                .assignee(assignee)
                .speaker(speaker)
                .originText(originText)
                .build();
    }
}
