package meetings.minutes.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 일정 항목(Action Item) 수정을 위한 서비스 DTO.
 * 
 * <p>
 * 맥락: 회의록 수정 시 포함된 개별 일정들의 변경 사항을 전달하기 위해 사용된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>수정 대상 일정 ID 보관</li>
 *   <li>업데이트할 일정 정보(이름, 화자, 담당자, 기한 등) 보관</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleUpdateRequestDto {
    private Long id;
    private String name;
    private String speaker;
    private String assignee;
    private LocalDateTime dueAt;
    private String originText;
}
