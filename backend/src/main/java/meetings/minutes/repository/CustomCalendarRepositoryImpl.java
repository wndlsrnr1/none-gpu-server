package meetings.minutes.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPQLQuery;
import meetings.accounts.entity.QCompany;
import meetings.accounts.entity.QDepartment;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.entity.QMinutes;
import meetings.minutes.entity.QMinutesSchedule;
import meetings.session.entity.QSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * QueryDSL을 사용한 캘린더(MinutesSchedule) 커스텀 리포지토리 구현체.
 * 
 * <p>
 * 맥락: 복잡한 조인 조건과 동적 필터링을 타입 세이프하게 처리하기 위해 QueryDSL을 사용한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>독립 일정 및 회의록 연결 일정에 대한 통합 WHERE 조건 구성</li>
 *   <li>N+1 문제 방지를 위한 fetchJoin 적용</li>
 *   <li>날짜 범위(연/월/일) 계산 및 필터링</li>
 *   <li>페이징 및 총 개수 조회</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: CustomCalendarRepository -> CustomCalendarRepositoryImpl -> QueryDSL -> DB
 */
public class CustomCalendarRepositoryImpl extends QuerydslRepositorySupport
        implements CustomCalendarRepository {

    private static final QMinutesSchedule schedule = QMinutesSchedule.minutesSchedule;
    private static final QMinutes minutes = QMinutes.minutes;
    private static final QSession session = QSession.session;
    private static final QCompany company = QCompany.company;
    private static final QDepartment department = QDepartment.department;

    /**
     * CustomCalendarRepositoryImpl 인스턴스를 생성한다.
     * 
     * <p>
     * 맥락: 상위 클래스인 QuerydslRepositorySupport에 MinutesSchedule 엔티티 클래스를 전달하여 초기화한다.
     */
    public CustomCalendarRepositoryImpl() {
        super(MinutesSchedule.class);
    }

    @Override
    public Page<MinutesSchedule> findAllWithFilters(
            Long companyId,
            Integer year,
            Integer month,
            Integer day,
            Long departmentId,
            Pageable pageable) {

        // Build WHERE condition
        BooleanExpression whereCondition = buildWhereCondition(
                companyId, year, month, day, departmentId);

        // Create base query with JOINs
        // Use leftJoin for minutes to support independent schedules (minutes is null)
        // Use fetchJoin when minutes is not null to prevent N+1 query when accessing
        // minutes.title in CalendarDto
        JPQLQuery<MinutesSchedule> query = from(schedule)
                .leftJoin(schedule.minutes, minutes).fetchJoin()
                .leftJoin(schedule.department, department)
                .leftJoin(schedule.company, company)
                .leftJoin(minutes.session, session)
                .where(whereCondition);

        // Apply pagination and fetch results
        List<MinutesSchedule> content = getQuerydsl().applyPagination(pageable, query).fetch();

        // Fetch total count (without pagination)
        long total = query.fetchCount();

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public Optional<MinutesSchedule> findByIdAndCompanyId(Long id, Long companyId) {
        // Build WHERE condition: (minutes IS NULL AND schedule.company.id = companyId) OR
        // (minutes IS NOT NULL AND session.company.id = companyId)
        BooleanExpression companyCondition = schedule.minutes.isNull()
                .and(schedule.company.id.eq(companyId))
                .or(schedule.minutes.isNotNull().and(session.company.id.eq(companyId)));

        // Create query with JOINs
        JPQLQuery<MinutesSchedule> query = from(schedule)
                .leftJoin(schedule.minutes, minutes).fetchJoin()
                .leftJoin(schedule.company, company)
                .leftJoin(schedule.department, department)
                .leftJoin(minutes.session, session)
                .where(schedule.id.eq(id).and(companyCondition));

        // Fetch single result
        MinutesSchedule result = query.fetchOne();
        return Optional.ofNullable(result);
    }

    /**
     * Builds the WHERE condition by combining all filter conditions.
     * 
     * <p>
     * Handles both schedules linked to minutes and independent schedules:
     * <ul>
     * <li>For independent schedules (minutes is null): Uses schedule.company and
     * schedule.department</li>
     * <li>For schedules linked to minutes (minutes is not null): Uses
     * session.company and session.department</li>
     * </ul>
     * 
     * <p>
     * Conditions are combined with AND logic for filters, and OR logic for
     * company/department ownership validation.
     * Null conditions are automatically excluded (QueryDSL behavior).
     * 
     * <p>
     * Filter parameter handling:
     * <ul>
     * <li>companyId: Required, must not be null</li>
     * <li>year/month/day: Optional, null values are excluded</li>
     * <li>departmentId: Optional, null values are excluded</li>
     * </ul>
     * 
     * @param companyId    Company ID (must not be null)
     * @param year         Filter year (null = condition not used)
     * @param month        Filter month (null = condition not used)
     * @param day          Filter day (null = condition not used)
     * @param departmentId Filter department ID (null = condition not used)
     * @return Combined BooleanExpression for WHERE clause
     */
    private BooleanExpression buildWhereCondition(
            Long companyId,
            Integer year,
            Integer month,
            Integer day,
            Long departmentId) {

        // Company filter: (minutes IS NULL AND schedule.company.id = companyId) OR
        // (minutes IS NOT NULL AND session.company.id = companyId)
        BooleanExpression companyCondition = schedule.minutes.isNull()
                .and(schedule.company.id.eq(companyId))
                .or(schedule.minutes.isNotNull().and(session.company.id.eq(companyId)));

        // Department filter
        BooleanExpression departmentExpr = departmentCondition(departmentId);
        if (departmentExpr != null) {
            companyCondition = companyCondition.and(departmentExpr);
        }

        // Date filter
        BooleanExpression dateExpr = dateRangeCondition(year, month, day);
        if (dateExpr != null) {
            companyCondition = companyCondition.and(dateExpr);
        }

        return companyCondition;
    }

    /**
     * Creates a condition for department filter.
     * 
     * <p>
     * Handles both schedules linked to minutes and independent schedules:
     * <ul>
     * <li>For independent schedules (minutes is null): Uses schedule.department.id</li>
     * <li>For schedules linked to minutes (minutes is not null): Uses
     * session.department.id</li>
     * </ul>
     * 
     * <p>
     * Returns null if departmentId is null (condition will be excluded).
     * 
     * @param departmentId Department ID to filter (null = condition not used)
     * @return BooleanExpression for department filter, or null if departmentId is
     *         null
     */
    private BooleanExpression departmentCondition(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        // (minutes IS NULL AND schedule.department.id = departmentId) OR
        // (minutes IS NOT NULL AND session.department.id = departmentId)
        return schedule.minutes.isNull().and(schedule.department.id.eq(departmentId))
                .or(schedule.minutes.isNotNull().and(session.department.id.eq(departmentId)));
    }

    /**
     * Creates a condition for date range filter based on year, month, and day.
     * 
     * <p>
     * This method filters schedules based on the {@code dueAt} field of the
     * MinutesSchedule entity.
     * Supports filtering by:
     * <ul>
     * <li>Year only: Filters all schedules where {@code dueAt} falls within the
     * specified year</li>
     * <li>Year + Month: Filters all schedules where {@code dueAt} falls within the
     * specified year and month</li>
     * <li>Year + Month + Day: Filters schedules where {@code dueAt} falls on the
     * specific date</li>
     * </ul>
     * 
     * <p>
     * Returns null if year is null (condition will be excluded).
     * 
     * @param year  Filter year for {@code dueAt} field (null = condition not used)
     * @param month Filter month for {@code dueAt} field (null = condition not used,
     *              but year must be provided)
     * @param day   Filter day for {@code dueAt} field (null = condition not used,
     *              but year and month must be provided)
     * @return BooleanExpression for date range filter based on {@code dueAt} field,
     *         or null if year is null
     */
    private BooleanExpression dateRangeCondition(Integer year, Integer month, Integer day) {
        if (year == null) {
            return null;
        }

        LocalDateTime start;
        LocalDateTime end;

        if (month != null) {
            if (day != null) {
                // Specific day
                start = LocalDateTime.of(LocalDate.of(year, month, day), LocalTime.MIN);
                end = LocalDateTime.of(LocalDate.of(year, month, day), LocalTime.MAX);
            } else {
                // Specific month
                LocalDate firstDay = LocalDate.of(year, month, 1);
                start = LocalDateTime.of(firstDay, LocalTime.MIN);
                end = LocalDateTime.of(firstDay.withDayOfMonth(firstDay.lengthOfMonth()), LocalTime.MAX);
            }
        } else {
            // Specific year
            start = LocalDateTime.of(LocalDate.of(year, 1, 1), LocalTime.MIN);
            end = LocalDateTime.of(LocalDate.of(year, 12, 31), LocalTime.MAX);
        }

        return schedule.dueAt.goe(start).and(schedule.dueAt.loe(end));
    }
}
