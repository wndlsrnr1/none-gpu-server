package meetings.minutes.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 캘린더 일정(MinutesSchedule) 생성을 위한 서비스 DTO.
 * 
 * <p>
 * 맥락: 서비스 계층 내에서 새로운 일정을 생성할 때 필요한 데이터를 전달한다. 
 * 회의록에 연결된 일정 뿐만 아니라 독립적인 일정 생성도 지원한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정 생성에 필요한 비즈니스 데이터(이름, 기한, 담당자 등) 보관</li>
 *   <li>연결할 회의록 ID 및 부서 ID 정보 보관</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarCreateRequestDto {

    /**
     * Minutes ID to link this schedule to.
     * If null, creates an independent schedule (not linked to any minutes).
     */
    private Long minutesId;

    /**
     * Department ID this schedule belongs to.
     * If null, the schedule is not assigned to any specific department.
     */
    private Long departmentId;

    /**
     * Schedule name or description.
     */
    private String name;

    /**
     * Due date and time for the schedule.
     */
    private LocalDateTime dueAt;

    /**
     * Person responsible for executing the schedule.
     */
    private String assignee;

    /**
     * Person who made the utterance.
     */
    private String speaker;

    /**
     * Original utterance text that mentioned this schedule.
     */
    private String originText;
}
