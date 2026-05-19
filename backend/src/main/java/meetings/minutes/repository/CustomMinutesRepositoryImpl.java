package meetings.minutes.repository;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.Subgraph;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.QCompany;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.QMinutes;
import meetings.session.entity.QSession;
import meetings.session.entity.Session;
import meetings.template.entity.MinutesTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CriteriaBuilder를 사용한 Minutes 엔티티용 커스텀 리포지토리 구현체.
 * 
 * <p>
 * 맥락: 복잡한 동적 쿼리를 타입 세이프하게 생성하기 위해 CriteriaBuilder 및 QueryDSL을 사용한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>필터 조건에 따른 동적 Predicate 생성</li>
 *   <li>페이징 및 정렬이 포함된 검색 쿼리 실행</li>
 *   <li>카운트 쿼리를 통한 페이징 메타데이터 제공</li>
 *   <li>QueryDSL을 사용한 회사 소유권 검증 조회 및 집계</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: CustomMinutesRepository -> CustomMinutesRepositoryImpl -> EntityManager/CriteriaBuilder -> DB
 */
@Repository
@RequiredArgsConstructor
public class CustomMinutesRepositoryImpl implements CustomMinutesRepository {

    private final EntityManager entityManager;
    private final JPAQueryFactory queryFactory;

    private static final QMinutes minutes = QMinutes.minutes;
    private static final QSession session = QSession.session;
    private static final QCompany company = QCompany.company;

    @Override
    public Page<Minutes> findAllWithFilters(
            Long companyId,
            String keyword,
            LocalDateTime meetingAtFrom,
            LocalDateTime meetingAtTo,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            String departmentName,
            String templateName,
            Long createdById,
            Long categoryId,
            Pageable pageable) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        // Build main query
        CriteriaQuery<Minutes> query = cb.createQuery(Minutes.class);
        Root<Minutes> root = query.from(Minutes.class);

        // Join with Session and Company for companyId filtering
        Join<Minutes, Session> sessionJoin = root.join("session", JoinType.INNER);
        Join<Session, Company> companyJoin = sessionJoin.join("company", JoinType.INNER);

        List<Predicate> predicates = buildPredicates(
                query, root, companyJoin, cb,
                companyId, keyword,
                meetingAtFrom, meetingAtTo,
                createdAtFrom, createdAtTo,
                updatedAtFrom, updatedAtTo,
                departmentName, templateName, createdById, categoryId);

        query.where(predicates.toArray(new Predicate[0]));

        // Apply sorting
        applySorting(query, root, cb, pageable);

        // Execute main query with pagination
        TypedQuery<Minutes> typedQuery = entityManager.createQuery(query);
        EntityGraph<Minutes> minutesGraph = entityManager.createEntityGraph(Minutes.class);
        Subgraph<Session> sessionGraph = minutesGraph.addSubgraph("session", Session.class);
        sessionGraph.addAttributeNodes("recording");
        typedQuery.setHint("jakarta.persistence.fetchgraph", minutesGraph);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Minutes> results = typedQuery.getResultList();

        // Build count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Minutes> countRoot = countQuery.from(Minutes.class);

        // Joins for count query
        Join<Minutes, Session> countSessionJoin = countRoot.join("session", JoinType.INNER);
        Join<Session, Company> countCompanyJoin = countSessionJoin.join("company", JoinType.INNER);

        List<Predicate> countPredicates = buildPredicates(
                countQuery, countRoot, countCompanyJoin, cb,
                companyId, keyword,
                meetingAtFrom, meetingAtTo,
                createdAtFrom, createdAtTo,
                updatedAtFrom, updatedAtTo,
                departmentName, templateName, createdById, categoryId);

        countQuery.select(cb.count(countRoot));
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(results, pageable, total);
    }

    private List<Predicate> buildPredicates(
            CriteriaQuery<?> query,
            Root<Minutes> root,
            Join<Session, Company> companyJoin,
            CriteriaBuilder cb,
            Long companyId,
            String keyword,
            LocalDateTime meetingAtFrom,
            LocalDateTime meetingAtTo,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            String departmentName,
            String templateName,
            Long createdById,
            Long categoryId) {

        List<Predicate> predicates = new ArrayList<>();

        // 1. Company ID filter (Required)
        predicates.add(cb.equal(companyJoin.get("id"), companyId));

        // 2. Keyword search (OR condition across title, summary, fullContent)
        if (keyword != null && !keyword.isBlank()) {
            String lowerKeyword = keyword.toLowerCase();
            String likePattern = "%" + lowerKeyword + "%";

            Predicate titleLike = cb.like(cb.lower(root.get("title")), likePattern);
            Predicate summaryLike = cb.like(cb.lower(root.get("summary")), likePattern);
            Predicate contentLike = cb.like(cb.lower(root.get("fullContent")), likePattern);

            predicates.add(cb.or(titleLike, summaryLike, contentLike));
        }

        // 3. Date range filters
        addDateRangePredicate(predicates, cb, root.get("meetingAt"), meetingAtFrom, meetingAtTo);
        addDateRangePredicate(predicates, cb, root.get("createdAt"), createdAtFrom, createdAtTo);
        addDateRangePredicate(predicates, cb, root.get("updatedAt"), updatedAtFrom, updatedAtTo);

        // 4. Exact match filters
        if (departmentName != null && !departmentName.isBlank()) {
            predicates.add(cb.equal(root.get("departmentName"), departmentName));
        }

        if (templateName != null && !templateName.isBlank()) {
            predicates.add(cb.equal(root.get("templateName"), templateName));
        }

        if (createdById != null) {
            predicates.add(cb.equal(root.get("createdBy").get("id"), createdById));
        }

        if (categoryId != null) {
            predicates.add(buildTemplateCategoryPredicate(query, root, cb, companyId, categoryId));
        }

        return predicates;
    }

    private Predicate buildTemplateCategoryPredicate(
            CriteriaQuery<?> query,
            Root<Minutes> root,
            CriteriaBuilder cb,
            Long companyId,
            Long categoryId) {

        Subquery<Long> templateSubquery = query.subquery(Long.class);
        Root<MinutesTemplate> templateRoot = templateSubquery.from(MinutesTemplate.class);

        templateSubquery.select(cb.literal(1L));
        templateSubquery.where(
                cb.equal(templateRoot.get("company").get("id"), companyId),
                cb.equal(templateRoot.get("category").get("id"), categoryId),
                cb.equal(templateRoot.get("name"), root.get("templateName"))
        );

        return cb.exists(templateSubquery);
    }

    private void addDateRangePredicate(
            List<Predicate> predicates,
            CriteriaBuilder cb,
            Path<LocalDateTime> path,
            LocalDateTime from,
            LocalDateTime to) {

        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(path, from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(path, to));
        }
    }

    private void applySorting(
            CriteriaQuery<Minutes> query,
            Root<Minutes> root,
            CriteriaBuilder cb,
            Pageable pageable) {

        if (!pageable.getSort().isSorted()) {
            return;
        }

        List<Order> orders = new ArrayList<>();
        pageable.getSort().forEach(order -> {
            Path<?> path = root.get(order.getProperty());
            Order jpaOrder = order.isAscending()
                    ? cb.asc(path)
                    : cb.desc(path);
            orders.add(jpaOrder);
        });
        query.orderBy(orders);
    }

    @Override
    public Optional<Minutes> findByIdAndCompanyId(Long id, Long companyId) {
        // Build query using QueryDSL: minutes.id = id AND session.company.id =
        // companyId
        Minutes result = queryFactory
                .selectFrom(minutes)
                .join(minutes.session, session)
                .join(session.company, company)
                .where(minutes.id.eq(id).and(session.company.id.eq(companyId)))
                .fetchOne();

        return Optional.ofNullable(result);
    }

    @Override
    public long countByCompanyId(Long companyId) {
        Long count = queryFactory
                .select(minutes.count())
                .from(minutes)
                .join(minutes.session, session)
                .join(session.company, company)
                .where(company.id.eq(companyId))
                .fetchOne();
        return count != null ? count : 0L;
    }
}
