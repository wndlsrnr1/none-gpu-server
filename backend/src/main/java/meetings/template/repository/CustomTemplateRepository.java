package meetings.template.repository;

import meetings.template.entity.MinutesTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Custom repository interface for MinutesTemplate entity with dynamic queries.
 * 
 * <p>
 * This interface defines custom query methods that cannot be expressed using
 * Spring Data JPA method naming conventions or simple @Query annotations.
 * These methods are implemented using CriteriaBuilder for dynamic queries.
 * 
 * <p>
 * Implementation class: {@link CustomTemplateRepositoryImpl}
 */
public interface CustomTemplateRepository {

    /**
     * Finds all templates with filters, search, and pagination.
     * 
     * <p>
     * This method supports filtering by company ID (required), keyword
     * (name/description search),
     * and department name. All filters except companyId are optional and combined
     * with AND logic.
     * 
     * <p>
     * Filter behavior:
     * <ul>
     * <li>companyId: Required filter for company ownership validation</li>
     * <li>keyword: Searches in name and description fields using LIKE
     * (case-insensitive, OR condition)</li>
     * <li>departmentName: Exact match filter for department name</li>
     * </ul>
     * 
     * <p>
     * Empty value handling:
     * <ul>
     * <li>keyword: null or blank values are ignored (no keyword filter
     * applied)</li>
     * <li>departmentName: null or blank values are ignored (no department filter
     * applied)</li>
     * </ul>
     * 
     * <p>
     * Sorting and pagination are handled by the Pageable parameter.
     * 
     * @param companyId      Company ID (must not be null, required for ownership
     *                       validation)
     * @param keyword        Search keyword for name or description (optional, null
     *                       or blank to ignore)
     * @param departmentName Department name filter (optional, null or blank to
     *                       ignore)
     * @param pageable       Pageable object for pagination and sorting (must not be
     *                       null)
     * @return Page of MinutesTemplate entities matching the filters
     */
    Page<MinutesTemplate> findAllWithFilters(
            Long companyId,
            String keyword,
            String departmentName,
            Pageable pageable);

    Page<MinutesTemplate> findAllWithFilters(
            Long companyId,
            String keyword,
            String departmentName,
            Long categoryId,
            Pageable pageable);
}
