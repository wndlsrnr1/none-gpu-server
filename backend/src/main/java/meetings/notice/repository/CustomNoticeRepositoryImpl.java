package meetings.notice.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Criteria-based notice query implementation.
 */
@Repository
@RequiredArgsConstructor
public class CustomNoticeRepositoryImpl implements CustomNoticeRepository {

    private final EntityManager entityManager;

    @Override
    public Page<Notice> findAllForPublic(
            String category,
            String keyword,
            Set<NoticeAudience> visibleAudiences,
            Pageable pageable) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Notice> query = criteriaBuilder.createQuery(Notice.class);
        Root<Notice> root = query.from(Notice.class);
        List<Predicate> predicates = new ArrayList<>();

        predicates.add(root.get("audience").in(visibleAudiences));
        if (category != null) {
            predicates.add(criteriaBuilder.equal(root.get("category").get("code"), category));
        }
        if (keyword != null && !keyword.isBlank()) {
            String likePattern = "%" + keyword.toLowerCase() + "%";
            Expression<String> title = criteriaBuilder.lower(root.get("title"));
            Expression<String> summary = criteriaBuilder.lower(root.get("summary"));
            Expression<String> content = criteriaBuilder.lower(root.get("content"));
            predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(title, likePattern),
                    criteriaBuilder.like(summary, likePattern),
                    criteriaBuilder.like(content, likePattern)));
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(resolveOrders(criteriaBuilder, root, pageable));

        TypedQuery<Notice> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Notice> results = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = criteriaBuilder.createQuery(Long.class);
        Root<Notice> countRoot = countQuery.from(Notice.class);
        List<Predicate> countPredicates = new ArrayList<>();
        countPredicates.add(countRoot.get("audience").in(visibleAudiences));
        if (category != null) {
            countPredicates.add(criteriaBuilder.equal(countRoot.get("category").get("code"), category));
        }
        if (keyword != null && !keyword.isBlank()) {
            String likePattern = "%" + keyword.toLowerCase() + "%";
            Expression<String> title = criteriaBuilder.lower(countRoot.get("title"));
            Expression<String> summary = criteriaBuilder.lower(countRoot.get("summary"));
            Expression<String> content = criteriaBuilder.lower(countRoot.get("content"));
            countPredicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(title, likePattern),
                    criteriaBuilder.like(summary, likePattern),
                    criteriaBuilder.like(content, likePattern)));
        }
        countQuery.select(criteriaBuilder.count(countRoot));
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(results, pageable, total);
    }

    @Override
    public Page<Notice> findAllForAdmin(
            String category,
            NoticeAudience audience,
            String keyword,
            Boolean isPinned,
            Pageable pageable) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Notice> query = criteriaBuilder.createQuery(Notice.class);
        Root<Notice> root = query.from(Notice.class);
        List<Predicate> predicates = new ArrayList<>();

        if (category != null) {
            predicates.add(criteriaBuilder.equal(root.get("category").get("code"), category));
        }
        if (audience != null) {
            predicates.add(criteriaBuilder.equal(root.get("audience"), audience));
        }
        if (isPinned != null) {
            predicates.add(criteriaBuilder.equal(root.get("isPinned"), isPinned));
        }
        if (keyword != null && !keyword.isBlank()) {
            String likePattern = "%" + keyword.toLowerCase() + "%";
            Expression<String> title = criteriaBuilder.lower(root.get("title"));
            Expression<String> summary = criteriaBuilder.lower(root.get("summary"));
            Expression<String> content = criteriaBuilder.lower(root.get("content"));
            predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(title, likePattern),
                    criteriaBuilder.like(summary, likePattern),
                    criteriaBuilder.like(content, likePattern)));
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(resolveOrders(criteriaBuilder, root, pageable));

        TypedQuery<Notice> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Notice> results = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = criteriaBuilder.createQuery(Long.class);
        Root<Notice> countRoot = countQuery.from(Notice.class);
        List<Predicate> countPredicates = new ArrayList<>();
        if (category != null) {
            countPredicates.add(criteriaBuilder.equal(countRoot.get("category").get("code"), category));
        }
        if (audience != null) {
            countPredicates.add(criteriaBuilder.equal(countRoot.get("audience"), audience));
        }
        if (isPinned != null) {
            countPredicates.add(criteriaBuilder.equal(countRoot.get("isPinned"), isPinned));
        }
        if (keyword != null && !keyword.isBlank()) {
            String likePattern = "%" + keyword.toLowerCase() + "%";
            Expression<String> title = criteriaBuilder.lower(countRoot.get("title"));
            Expression<String> summary = criteriaBuilder.lower(countRoot.get("summary"));
            Expression<String> content = criteriaBuilder.lower(countRoot.get("content"));
            countPredicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(title, likePattern),
                    criteriaBuilder.like(summary, likePattern),
                    criteriaBuilder.like(content, likePattern)));
        }
        countQuery.select(criteriaBuilder.count(countRoot));
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        Long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(results, pageable, total);
    }

    private List<Order> resolveOrders(CriteriaBuilder criteriaBuilder, Root<Notice> root, Pageable pageable) {
        List<Order> orders = new ArrayList<>();
        if (pageable.getSort().isSorted()) {
            pageable.getSort().forEach(sortOrder -> {
                if (sortOrder.isAscending()) {
                    orders.add(criteriaBuilder.asc(root.get(sortOrder.getProperty())));
                } else {
                    orders.add(criteriaBuilder.desc(root.get(sortOrder.getProperty())));
                }
            });
            return orders;
        }

        orders.add(criteriaBuilder.desc(root.get("isPinned")));
        orders.add(criteriaBuilder.desc(root.get("publishedAt")));
        return orders;
    }
}
