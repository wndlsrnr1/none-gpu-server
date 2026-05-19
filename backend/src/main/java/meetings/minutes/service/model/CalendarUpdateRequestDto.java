package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 캘린더 일정(MinutesSchedule) 수정을 위한 서비스 DTO.
 * 
 * <p>
 * 맥락: 서비스 계층 내에서 기존 일정 정보를 업데이트할 때 사용된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>수정 가능한 일정 정보(이름, 기한, 담당자, 발화자, 원문) 보관</li>
 * </ul>
 */
@Getter
@Builder
public class CalendarUpdateRequestDto {
    private final String name;
    private final LocalDateTime dueAt;
    private final String assignee;
    private final String speaker;
    private final String originText;
}
