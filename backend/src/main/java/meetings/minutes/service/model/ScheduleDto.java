package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.minutes.entity.MinutesSchedule;

import java.time.LocalDateTime;

/**
 * 일정 항목(MinutesSchedule) 정보를 전달하는 서비스 DTO.
 * 
 * <p>
 * 맥락: 회의록 상세 정보 조회 시 포함되는 개별 일정들의 데이터를 보관한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정의 기본 정보(ID, 이름, 화자, 담당자, 기한, 원문) 보관</li>
 *   <li>엔티티로부터 DTO 생성을 위한 정적 팩토리 메서드(of) 제공</li>
 * </ul>
 */
@Getter
@Builder
public class ScheduleDto {

    private final Long id;
    private final String name;
    private final String speaker;
    private final String assignee;
    private final LocalDateTime dueAt;
    private final String originText;

    public static ScheduleDto of(MinutesSchedule entity) {
        return ScheduleDto.builder()
                .id(entity.getId())
                .name(entity.getName())
                .speaker(entity.getSpeaker())
                .assignee(entity.getAssignee())
                .dueAt(entity.getDueAt())
                .originText(entity.getOriginText())
                .build();
    }
}
