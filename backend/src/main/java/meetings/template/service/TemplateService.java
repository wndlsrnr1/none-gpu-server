package meetings.template.service;

import meetings.template.service.model.TemplateCreateRequestDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for template-related business logic.
 * 
 * <p>
 * This interface defines the contract for template operations.
 * It follows Effective Java Item 20 principle by separating interface from
 * implementation.
 * 
 * <p>
 * Key operations:
 * <ul>
 * <li>create: Create a new meeting minutes template</li>
 * <li>retrieve: Retrieve a meeting minutes template by ID</li>
 * <li>update: Update an existing meeting minutes template</li>
 * <li>delete: Delete a meeting minutes template</li>
 * <li>list: List meeting minutes templates with filters and pagination</li>
 * </ul>
 */
public interface TemplateService {

        /**
         * Creates a new meeting minutes template.
         * 
         * <p>
         * This method creates a template with the provided configuration.
         * The company ID is extracted from the authenticated user's membership.
         * If departmentName is provided, it will find or create the department.
         * If isDefault is true, it will set the template as the default template for
         * the company/department.
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership</li>
         * <li>Template name must be unique within the company/department scope</li>
         * <li>Company must exist</li>
         * <li>If departmentName is provided, department will be found or created</li>
         * <li>If isDefault is true, the template will be set as default (replacing any
         * existing default)</li>
         * </ul>
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param requestDto Template creation request DTO (must not be null)
         * @return TemplateDto containing the created template information
         * @throws meetings.common.exception.ClientException if validation fails or
         *                                                   business rules are violated
         */
        TemplateDto create(Long userId, TemplateCreateRequestDto requestDto);

        /**
         * Retrieves a meeting minutes template by ID.
         * 
         * <p>
         * This method retrieves a template by its ID. Only templates belonging to the
         * authenticated user's company can be retrieved.
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership</li>
         * <li>Template must exist</li>
         * <li>Template must belong to the user's company</li>
         * </ul>
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param templateId Template ID to retrieve (must not be null)
         * @return TemplateDto containing the template information
         * @throws meetings.common.exception.ClientException if template is not found or
         *                                                   belongs to a different
         *                                                   company
         */
        TemplateDto retrieve(Long userId, Long templateId);

        /**
         * Updates an existing meeting minutes template.
         * 
         * <p>
         * This method updates a template with the provided configuration. Only fields
         * that are not null in the request DTO are updated. Null fields are ignored,
         * preserving existing values.
         * The company ID is extracted from the authenticated user's membership.
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership</li>
         * <li>Template must exist and belong to the user's company</li>
         * <li>Template name must be unique within the company/department scope
         * (excluding current template)</li>
         * <li>Department can be changed (company-wide to department-specific, or vice
         * versa)</li>
         * <li>If departmentName is provided, department will be found or created</li>
         * <li>If isDefault is true, the template will be set as default (replacing any
         * existing default)</li>
         * <li>If isDefault is false and the template was the default, it will be
         * removed from default</li>
         * </ul>
         * 
         * <p>
         * Update behavior:
         * <ul>
         * <li>Partial updates: Only non-null fields are updated</li>
         * <li>Department change: If departmentName changes, the template is moved to
         * the new department</li>
         * <li>Department removal: If departmentName is explicitly set to null, template
         * becomes company-wide</li>
         * <li>Name validation: Only validates uniqueness if name is being changed</li>
         * </ul>
         * 
         * <p>
         * Logo File Handling:
         * <ul>
         * <li>If logoFile is provided (not null and not empty): Old logo is deleted (if
         * exists), new logo is saved.</li>
         * <li>If logoFile is null/empty: Existing logo is preserved.</li>
         * </ul>
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param templateId Template ID to update (must not be null)
         * @param requestDto Template update request DTO (must not be null)
         * @param logoFile   New logo file to upload (optional, null/empty to preserve
         *                   existing)
         * @return TemplateDto containing the updated template information
         * @throws meetings.common.exception.ClientException if validation fails or
         *                                                   business rules are violated
         */
        TemplateDto update(Long userId, Long templateId, TemplateUpdateRequestDto requestDto,
                        org.springframework.web.multipart.MultipartFile logoFile);

        /**
         * Deletes a meeting minutes template.
         * 
         * <p>
         * This method deletes a template by its ID. Only templates belonging to the
         * authenticated user's company can be deleted.
         * When a template is deleted, any DefaultTemplate entries referencing it are
         * also removed.
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership</li>
         * <li>Template must exist</li>
         * <li>Template must belong to the user's company</li>
         * </ul>
         * 
         * <p>
         * Transaction behavior:
         * <ul>
         * <li>This method runs within a transaction</li>
         * <li>If an error occurs, all changes are automatically rolled back</li>
         * <li>On success, the template and related DefaultTemplate entries are
         * permanently deleted</li>
         * </ul>
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param templateId Template ID to delete (must not be null)
         * @throws meetings.common.exception.ClientException if template is not found or
         *                                                   belongs to a different
         *                                                   company
         */
        void delete(Long userId, Long templateId);

        /**
         * Lists meeting minutes templates with filters and pagination.
         * 
         * <p>
         * This method retrieves a paginated list of templates belonging to the
         * authenticated user's company.
         * Supports filtering by keyword (name/description search) and department name.
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership</li>
         * <li>Only templates belonging to the user's company are returned</li>
         * <li>Empty or blank filter values are ignored (all company templates are
         * returned)</li>
         * </ul>
         * 
         * <p>
         * Filter behavior:
         * <ul>
         * <li>keyword: Searches in name and description fields (case-insensitive, OR
         * condition)</li>
         * <li>departmentName: Filters by exact department name match</li>
         * </ul>
         * 
         * @param userId         User ID from authentication (must not be null)
         * @param keyword        Search keyword for name or description (optional, null
         *                       or blank to ignore)
         * @param departmentName Department name filter (optional, null or blank to
         *                       ignore)
         * @param pageable       Pageable object for pagination and sorting (must not be
         *                       null)
         * @return Page of TemplateDto containing template information
         * @throws meetings.common.exception.ClientException if user does not have an
         *                                                   active membership
         */
        Page<TemplateDto> list(Long userId, String keyword, String departmentName, Pageable pageable);

        Page<TemplateDto> list(Long userId, String keyword, String departmentName, Long categoryId, Pageable pageable);

        /**
         * Gets the company ID from the user's active membership.
         * 
         * <p>
         * This helper method is used by controllers to get company ID for operations
         * that need it before calling service methods (e.g., file path generation).
         * 
         * @param userId User ID from authentication (must not be null)
         * @return Company ID
         * @throws meetings.common.exception.ClientException if user does not have an
         *                                                   active membership
         */
        Long getCompanyIdFromUser(Long userId);

        /**
         * Updates the logo file ID for an existing template.
         * 
         * <p>
         * This method is used after template creation to set the logo file ID
         * once the template ID is available for file path generation.
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param templateId Template ID to update (must not be null)
         * @param logoFileId Logo file ID to set (may be null to remove logo)
         * @throws meetings.common.exception.ClientException if template not found or
         *                                                   belongs to a different
         *                                                   company, or logo file not
         *                                                   found
         */
        void updateLogoFileId(Long userId, Long templateId, Long logoFileId);

        /**
         * Creates a new template with logo file upload.
         * 
         * <p>
         * This method creates a template and handles logo file upload in a single
         * transaction. The logo file is saved after template creation to generate
         * the correct file path using the template ID.
         * 
         * @param userId     User ID from authentication (must not be null)
         * @param requestDto Template creation request DTO (must not be null)
         * @param logoFile   Logo file to upload (may be null or empty)
         * @return TemplateDto containing the created template information
         * @throws meetings.common.exception.ClientException if validation fails or
         *                                                   business rules are violated
         */
        TemplateDto createWithLogoFile(Long userId, TemplateCreateRequestDto requestDto,
                        org.springframework.web.multipart.MultipartFile logoFile);

}
