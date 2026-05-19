package meetings.template.repository;

import meetings.template.entity.MinutesTemplate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for MinutesTemplate entity.
 * 
 * <p>
 * This repository provides data access methods for managing meeting minutes
 * templates.
 * Templates can be company-wide (department is null) or department-specific.
 */
@Repository
public interface MinutesTemplateRepository extends JpaRepository<MinutesTemplate, Long>, CustomTemplateRepository {

    /**
     * Checks if a template with the given name exists for a specific company and
     * department.
     * 
     * <p>
     * This method is used to validate template name uniqueness within a department
     * scope.
     * 
     * @param companyId    Company ID (must not be null)
     * @param departmentId Department ID (must not be null)
     * @param name         Template name (must not be null)
     * @return true if a template with the given name exists, false otherwise
     */
    boolean existsByCompanyIdAndDepartmentIdAndName(Long companyId, Long departmentId, String name);

    /**
     * Checks if a company-wide template with the given name exists.
     * 
     * <p>
     * This method is used to validate template name uniqueness for company-wide
     * templates
     * (where department is null).
     * 
     * @param companyId Company ID (must not be null)
     * @param name      Template name (must not be null)
     * @return true if a company-wide template with the given name exists, false
     *         otherwise
     */
    boolean existsByCompanyIdAndDepartmentIsNullAndName(Long companyId, String name);

    /**
     * Finds a template by ID and company ID.
     * 
     * <p>
     * This method retrieves a template only if it belongs to the specified company.
     * This prevents Lazy Loading issues and ensures company ownership validation
     * at the database level.
     * 
     * @param id        Template ID (must not be null)
     * @param companyId Company ID (must not be null)
     * @return Optional containing the template if found and belongs to the company,
     *         empty otherwise
     */
    Optional<MinutesTemplate> findByIdAndCompanyId(Long id, Long companyId);

    /**
     * Finds a template by ID and company ID with logo file eagerly loaded.
     * 
     * <p>
     * This method retrieves a template only if it belongs to the specified company,
     * and eagerly loads the logoFile relationship using EntityGraph.
     * This prevents LazyInitializationException when accessing logoFile outside the
     * transaction.
     * 
     * @param id        Template ID (must not be null)
     * @param companyId Company ID (must not be null)
     * @return Optional containing the template if found and belongs to the company,
     *         empty otherwise
     */
    @EntityGraph(attributePaths = { "logoFile" })
    Optional<MinutesTemplate> findWithLogoFileByIdAndCompanyId(Long id, Long companyId);

    /**
     * Checks if a template with the given name exists for a specific company and
     * department, excluding a specific template ID.
     * 
     * <p>
     * This method is used to validate template name uniqueness within a department
     * scope when updating a template. The excludeId parameter allows excluding the
     * current template from the duplicate check.
     * 
     * @param companyId    Company ID (must not be null)
     * @param departmentId Department ID (must not be null)
     * @param name         Template name (must not be null)
     * @param excludeId    Template ID to exclude from the check (must not be null)
     * @return true if a template with the given name exists (excluding the
     *         specified ID), false otherwise
     */
    boolean existsByCompanyIdAndDepartmentIdAndNameAndIdNot(Long companyId, Long departmentId, String name,
            Long excludeId);

    /**
     * Checks if a company-wide template with the given name exists, excluding a
     * specific template ID.
     * 
     * <p>
     * This method is used to validate template name uniqueness for company-wide
     * templates when updating a template. The excludeId parameter allows excluding
     * the current template from the duplicate check.
     * 
     * @param companyId Company ID (must not be null)
     * @param name      Template name (must not be null)
     * @param excludeId Template ID to exclude from the check (must not be null)
     * @return true if a company-wide template with the given name exists (excluding
     *         the specified ID), false otherwise
     */
    boolean existsByCompanyIdAndDepartmentIsNullAndNameAndIdNot(Long companyId, String name, Long excludeId);

    long countByCompanyId(Long companyId);

    Optional<MinutesTemplate> findFirstByCompanyIdAndName(Long companyId, String name);

    List<MinutesTemplate> findByCompanyIdAndCategoryId(Long companyId, Long categoryId);
}
