package meetings.template.service;

import meetings.template.entity.MinutesTemplate;

/**
 * Service interface for template query operations.
 * 
 * <p>
 * This service provides read-only access to MinutesTemplate for business logic.
 */
public interface TemplateQueryService {

    /**
     * Returns the template by ID.
     * 
     * @param templateId ID of the template to retrieve
     * @return MinutesTemplate found
     * @throws meetings.common.exception.ResourceNotFoundException if no template
     *                                                             found
     */
    MinutesTemplate getTemplateById(Long templateId);
}
