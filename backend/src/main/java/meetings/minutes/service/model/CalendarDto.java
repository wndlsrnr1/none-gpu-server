package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.minutes.entity.MinutesSchedule;

import java.time.LocalDateTime;

/**
 * 캘린더 일정(MinutesSchedule) 정보를 전달하는 서비스 DTO.
 * 
 * <p>
 * 맥락: 서비스 계층에서 일정 정보를 조회하여 컨트롤러로 반환할 때 사용된다.
 * 회의록 엔티티와의 연관 관계를 ID와 제목 문자열로 변환하여 포함한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정 상세 정보(명칭, 화자, 담당자, 기한 등) 보관</li>
 *   <li>연결된 회의록의 ID 및 제목 정보 제공</li>
 *   <li>엔티티로부터 DTO 생성을 위한 정적 팩토리 메서드(of) 제공</li>
 * </ul>
 */
@Getter
@Builder
public class CalendarDto {

    private final Long id;
    private final Long minutesId;
    private final String minutesTitle;
    private final String name;
    private final String speaker;
    private final String assignee;
    private final LocalDateTime dueAt;
    private final String originText;
    private final LocalDateTime utteredAt;
    private final LocalDateTime createdAt;

    /**
     * Creates a CalendarDto from a MinutesSchedule entity.
     * 
     * <p>
     * Note: The entity's minutes relationship should be eagerly fetched
     * (via fetchJoin) to avoid LazyInitializationException.
     * 
     * @param entity MinutesSchedule entity (must not be null, minutes must be
     *               fetched)
     * @return CalendarDto instance
     */
    public static CalendarDto of(MinutesSchedule entity) {
        return CalendarDto.builder()
                .id(entity.getId())
                .minutesId(entity.getMinutes() != null ? entity.getMinutes().getId() : null)
                .minutesTitle(entity.getMinutes() != null ? entity.getMinutes().getTitle() : null)
                .name(entity.getName())
                .speaker(entity.getSpeaker())
                .assignee(entity.getAssignee())
                .dueAt(entity.getDueAt())
                .originText(entity.getOriginText())
                .utteredAt(entity.getUtteredAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
