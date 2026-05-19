package meetings.template.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.template.entity.MinutesTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom repository implementation for MinutesTemplate entity using
 * CriteriaBuilder.
 * 
 * <p>
 * This class implements custom query methods using CriteriaBuilder for dynamic
 * queries.
 * It provides type-safe query building for complex filtering and search
 * operations.
 * 
 * <p>
 * Implementation details:
 * <ul>
 * <li>Uses CriteriaBuilder for type-safe dynamic queries</li>
 * <li>Builds dynamic WHERE conditions based on filter parameters</li>
 * <li>Handles pagination and sorting using Pageable</li>
 * <li>Null or blank conditions are excluded from the query</li>
 * </ul>
 */
@Repository
@RequiredArgsConstructor
public class CustomTemplateRepositoryImpl implements CustomTemplateRepository {

    private final EntityManager entityManager;

    @Override
    public Page<MinutesTemplate> findAllWithFilters(
            Long companyId,
            String keyword,
            String departmentName,
            Pageable pageable) {
        return findAllWithFilters(companyId, keyword, departmentName, null, pageable);
    }

    @Override
    public Page<MinutesTemplate> findAllWithFilters(
            Long companyId,
            String keyword,
            String departmentName,
            Long categoryId,
            Pageable pageable) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        // Build main query
        CriteriaQuery<MinutesTemplate> query = cb.createQuery(MinutesTemplate.class);
        Root<MinutesTemplate> root = query.from(MinutesTemplate.class);
        Join<MinutesTemplate, Company> companyJoin = root.join("company", JoinType.INNER);
        Join<MinutesTemplate, Department> departmentJoin = root.join("department", JoinType.LEFT);
        root.fetch("logoFile", JoinType.LEFT); // Eagerly fetch logoFile to avoid LazyInitializationException

        List<Predicate> predicates = buildPredicates(root, companyJoin, departmentJoin, cb, companyId, keyword,
                departmentName, categoryId);
        query.where(predicates.toArray(new Predicate[0]));

        // Apply sorting
        applySorting(query, root, cb, pageable);

        // Execute main query with pagination
        TypedQuery<MinutesTemplate> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<MinutesTemplate> results = typedQuery.getResultList();

        // Build count query with same predicates
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<MinutesTemplate> countRoot = countQuery.from(MinutesTemplate.class);
        Join<MinutesTemplate, Company> countCompanyJoin = countRoot.join("company", JoinType.INNER);
        Join<MinutesTemplate, Department> countDepartmentJoin = countRoot.join("department", JoinType.LEFT);

        List<Predicate> countPredicates = buildPredicates(countRoot, countCompanyJoin, countDepartmentJoin, cb,
                companyId, keyword, departmentName, categoryId);
        countQuery.select(cb.count(countRoot));
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(results, pageable, total);
    }

    /**
     * Builds predicates for filtering templates.
     * 
     * <p>
     * This method combines all filter conditions (company ID, keyword, department
     * name)
     * into a list of predicates. The predicates are used in both main query and
     * count query.
     * 
     * @param root           Root entity for the query (must not be null)
     * @param companyJoin    Join with Company entity (must not be null)
     * @param departmentJoin Join with Department entity (must not be null)
     * @param cb             CriteriaBuilder instance (must not be null)
     * @param companyId      Company ID filter (required, must not be null)
     * @param keyword        Search keyword (optional, null or blank to ignore)
     * @param departmentName Department name filter (optional, null or blank to
     *                       ignore)
     * @return List of predicates for WHERE clause
     */
    private List<Predicate> buildPredicates(
            Root<MinutesTemplate> root,
            Join<MinutesTemplate, Company> companyJoin,
            Join<MinutesTemplate, Department> departmentJoin,
            CriteriaBuilder cb,
            Long companyId,
            String keyword,
            String departmentName,
            Long categoryId) {

        List<Predicate> predicates = new ArrayList<>();

        // Company ID filter (required)
        predicates.add(cb.equal(companyJoin.get("id"), companyId));

        // Keyword search (name or description, OR condition)
        Predicate keywordPredicate = buildKeywordPredicate(root, cb, keyword);
        if (keywordPredicate != null) {
            predicates.add(keywordPredicate);
        }

        // Department name filter
        Predicate departmentPredicate = buildDepartmentPredicate(departmentJoin, cb, departmentName);
        if (departmentPredicate != null) {
            predicates.add(departmentPredicate);
        }

        if (categoryId != null) {
            predicates.add(cb.equal(root.get("category").get("id"), categoryId));
        }

        return predicates;
    }

    /**
     * Builds a predicate for keyword search in name or description fields.
     * 
     * <p>
     * This method creates a case-insensitive LIKE search condition that matches
     * the keyword in either the name or description field (OR condition).
     * Returns null if keyword is null or blank (condition will be excluded).
     * 
     * @param root    Root entity for the query (must not be null)
     * @param cb      CriteriaBuilder instance (must not be null)
     * @param keyword Search keyword (null or blank = condition not used)
     * @return Predicate for keyword search, or null if keyword is null or blank
     */
    private Predicate buildKeywordPredicate(Root<MinutesTemplate> root, CriteriaBuilder cb, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }

        String lowerKeyword = keyword.toLowerCase();
        Predicate namePredicate = cb.like(
                cb.lower(root.get("name")),
                "%" + lowerKeyword + "%");
        Predicate descriptionPredicate = cb.like(
                cb.lower(root.get("description")),
                "%" + lowerKeyword + "%");
        return cb.or(namePredicate, descriptionPredicate);
    }

    /**
     * Builds a predicate for department name filter.
     * 
     * <p>
     * This method creates an exact match condition for department name.
     * Returns null if departmentName is null or blank (condition will be excluded).
     * 
     * @param departmentJoin Join with Department entity (must not be null)
     * @param cb             CriteriaBuilder instance (must not be null)
     * @param departmentName Department name to filter (null or blank = condition
     *                       not used)
     * @return Predicate for department name filter, or null if departmentName is
     *         null or blank
     */
    private Predicate buildDepartmentPredicate(
            Join<MinutesTemplate, Department> departmentJoin,
            CriteriaBuilder cb,
            String departmentName) {

        if (departmentName == null || departmentName.isBlank()) {
            return null;
        }

        return cb.equal(departmentJoin.get("name"), departmentName);
    }

    /**
     * Applies sorting to the query based on Pageable sort specification.
     * 
     * <p>
     * This method applies sorting to the query if the Pageable contains sort
     * information.
     * If no sort is specified, the method does nothing.
     * 
     * @param query    CriteriaQuery to apply sorting to (must not be null)
     * @param root     Root entity for the query (must not be null)
     * @param cb       CriteriaBuilder instance (must not be null)
     * @param pageable Pageable object containing sort information (must not be
     *                 null)
     */
    private void applySorting(
            CriteriaQuery<MinutesTemplate> query,
            Root<MinutesTemplate> root,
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
}
