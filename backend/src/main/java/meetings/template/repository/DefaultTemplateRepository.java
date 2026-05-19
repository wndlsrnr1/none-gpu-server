package meetings.template.repository;

import meetings.template.entity.DefaultTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/**
 * Repository interface for DefaultTemplate entity.
 * 
 * <p>
 * This repository provides data access methods for managing default templates.
 * Default templates are stored separately from regular templates to improve
 * query efficiency when finding the default template for a company.
 * 
 * <p>
 * Key query methods:
 * <ul>
 * <li>findByCompanyId: Find company default template</li>
 * </ul>
 */
@Repository
public interface DefaultTemplateRepository extends JpaRepository<DefaultTemplate, Long> {

    /**
     * Finds the default template for the given company.
     * 
     * <p>
     * Default template scope is company-level.
     * 
     * @param companyId Company ID (must not be null)
     * @return Optional containing the default template if found, empty otherwise
     */
    Optional<DefaultTemplate> findByCompanyId(Long companyId);

    /**
     * Finds default templates that reference the given template ID.
     * 
     * <p>
     * This method is used to find and remove default template entries when a
     * template is no longer set as default.
     * 
     * @param templateId Template ID to search for (must not be null)
     * @return List of DefaultTemplate entities that reference the given template ID
     */
    java.util.List<DefaultTemplate> findByTemplate_Id(Long templateId);

    boolean existsByTemplate_Id(Long templateId);

    @Query("select dt.template.id from DefaultTemplate dt where dt.template.id in :templateIds")
    Set<Long> findTemplateIdsByTemplateIdIn(@Param("templateIds") Collection<Long> templateIds);
}
