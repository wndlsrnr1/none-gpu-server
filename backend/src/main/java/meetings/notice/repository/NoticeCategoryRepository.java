package meetings.notice.repository;

import meetings.notice.entity.NoticeCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for notice category persistence.
 */
@Repository
public interface NoticeCategoryRepository extends JpaRepository<NoticeCategory, Long> {

    Optional<NoticeCategory> findByCode(String code);

    Optional<NoticeCategory> findTopByOrderByDisplayOrderDesc();

    boolean existsByCode(String code);

    boolean existsByLabel(String label);

    boolean existsByLabelAndIdNot(String label, Long id);

    List<NoticeCategory> findAllByIsActiveTrueOrderByDisplayOrderAscIdAsc();

    @Query("""
            select category
            from NoticeCategory category
            where (:isActive is null or category.isActive = :isActive)
              and (:keyword is null or :keyword = ''
                or lower(category.code) like lower(concat('%', :keyword, '%'))
                or lower(category.label) like lower(concat('%', :keyword, '%')))
            """)
    Page<NoticeCategory> findAllByFilters(
            @Param("keyword") String keyword,
            @Param("isActive") Boolean isActive,
            Pageable pageable);
}
