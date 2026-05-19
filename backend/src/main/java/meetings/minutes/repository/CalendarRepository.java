package meetings.minutes.repository;

import meetings.minutes.entity.MinutesSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 캘린더 일정(MinutesSchedule) 관리를 위한 리포지토리 인터페이스.
 * 
 * <p>
 * 맥락: 회의록과 관련된 일정 또는 독립적인 일정을 관리하며, 
 * {@link CustomCalendarRepository}를 통해 QueryDSL 기반의 동적 검색 기능을 제공한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정 엔티티의 기본 CRUD 기능 제공</li>
 *   <li>필터 조건에 따른 일정 검색 (CustomCalendarRepository 상속)</li>
 *   <li>소유권 검증을 포함한 일정 조회</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: Service -> CalendarRepository -> DB (minutes_schedules 테이블)
 */
@Repository
public interface CalendarRepository extends JpaRepository<MinutesSchedule, Long>, CustomCalendarRepository {
    // findByIdAndCompanyId는 CustomCalendarRepository에서 구현됨
}
