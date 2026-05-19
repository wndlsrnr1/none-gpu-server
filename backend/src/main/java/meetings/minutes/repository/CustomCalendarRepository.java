package meetings.minutes.repository;

import meetings.minutes.entity.MinutesSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 캘린더(MinutesSchedule) 조회를 위한 QueryDSL 기반 커스텀 리포지토리 인터페이스.
 * 
 * <p>
 * 맥락: 날짜별(연/월/일) 필터링이나 부서별 필터링 등 동적 쿼리가 필요한 캘린더 기능을 지원한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>연/월/일 및 부서 정보를 활용한 일정 검색</li>
 *   <li>독립 일정 및 회의록 연결 일정에 대한 통합 소유권 검증 조회</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: Service -> CustomCalendarRepository -> CustomCalendarRepositoryImpl -> DB
 * 
 * <p>
 * 구현 클래스: {@link CustomCalendarRepositoryImpl}
 */
public interface CustomCalendarRepository {

    /**
     * 필터 및 페이지네이션을 적용하여 모든 일정을 조회한다.
     * 
     * <p>
     * 맥락: 캘린더 화면에서 특정 기간이나 부서의 일정을 목록 형태로 조회할 때 사용된다.
     * 
     * <p>
     * 데이터 흐름: Service -> Repository (QueryDSL 동적 쿼리) -> DB
     * 
     * <p>
     * 필터 동작:
     * <ul>
     * <li>companyId: 회사 소유권 검증을 위한 필수 필터</li>
     * <li>year: dueAt 필드 기준 연도 필터 (선택)</li>
     * <li>month: dueAt 필드 기준 월 필터 (선택, 연도 필요)</li>
     * <li>day: dueAt 필드 기준 일 필터 (선택, 연도/월 필요)</li>
     * <li>departmentId: 부서 ID 필터 (선택)</li>
     * </ul>
     * 
     * @param companyId    회사 ID (필수, 소유권 검증용)
     * @param year         조회 연도 (선택)
     * @param month        조회 월 (선택)
     * @param day          조회 일 (선택)
     * @param departmentId 부서 ID (선택)
     * @param pageable     페이지네이션 및 정렬 정보 (필수)
     * @return 필터 조건에 부합하는 일정 페이지 객체
     */
    Page<MinutesSchedule> findAllWithFilters(
            Long companyId,
            Integer year,
            Integer month,
            Integer day,
            Long departmentId,
            Pageable pageable);

    /**
     * ID와 회사 ID로 일정을 조회한다 (소유권 검증 포함).
     * 
     * <p>
     * 맥락: 일정 상세 조회나 수정/삭제 전 권한 확인을 위해 사용된다.
     * 독립 일정(회사 기반)과 회의록 연결 일정(세션 기반)의 검증 로직을 모두 포함한다.
     *
     * @param id        일정 ID
     * @param companyId 회사 ID
     * @return 해당 회사의 일정 정보 (Optional)
     */
    java.util.Optional<MinutesSchedule> findByIdAndCompanyId(Long id, Long companyId);
}
