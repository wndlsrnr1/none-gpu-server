package meetings.template.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import org.springframework.web.multipart.MultipartFile;
import meetings.template.entity.DefaultTemplate;
import meetings.template.entity.MinutesTemplate;
import meetings.template.entity.TemplateCategory;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.template.service.model.TemplateCreateRequestDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import meetings.template.validator.TemplateValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service implementation for template-related business logic.
 * 
 * <p>
 * This class implements the TemplateService interface and provides
 * business logic for template operations.
 * 
 * <p>
 * Key responsibilities:
 * <ul>
 * <li>Template creation with department handling</li>
 * <li>Template retrieval with company ownership validation</li>
 * <li>Default template management</li>
 * <li>Business rule validation</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TemplateServiceImpl implements TemplateService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name", "createdAt", "updatedAt");

    private static final int MAX_PAGE_SIZE = 100;

    private final MinutesTemplateRepository templateRepository;
    private final DefaultTemplateRepository defaultTemplateRepository;
    private final DepartmentRepository departmentRepository;
    private final MembershipRepository membershipRepository;
    private final TemplateCategoryRepository templateCategoryRepository;
    private final TemplateValidator templateValidator;
    private final FileLifecycleService fileLifecycleService;
    private final FileStorageService fileStorageService;

    @Override
    public TemplateDto create(Long userId, TemplateCreateRequestDto requestDto) {
        // 1. Get company from user's active membership
        Long companyId = getCompanyIdFromUserInternal(userId);
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));
        Company company = membership.getCompany();

        // 2. Handle department (find or create if departmentName is provided)
        Department department = null;
        if (requestDto.getDepartmentName() != null && !requestDto.getDepartmentName().isBlank()) {
            Optional<Department> departmentOptional = departmentRepository
                    .findByCompanyIdAndName(companyId, requestDto.getDepartmentName());

            if (departmentOptional.isPresent()) {
                department = departmentOptional.get();
            } else {
                // Create new department
                department = Department.builder()
                        .company(company)
                        .name(requestDto.getDepartmentName())
                        .isActive(true)
                        .build();
                department = departmentRepository.save(department);
            }
        }

        // 3. Validate template name uniqueness
        Long departmentId = department != null ? department.getId() : null;
        templateValidator.validateTemplateNameUnique(companyId, departmentId, requestDto.getName());

        File logoFile = null;
        if (requestDto.getLogoFileId() != null) {
            logoFile = fileLifecycleService.requireAvailableFile(requestDto.getLogoFileId(), "Logo file");
        }

        TemplateCategory category = resolveCategory(companyId, requestDto.getCategoryId());

        List<String> preparedOrders = templateValidator.prepareOrdersForCreate(requestDto.getOrders());

        // 5. Create and save MinutesTemplate
        MinutesTemplate template = MinutesTemplate.builder()
                .company(company)
                .department(department)
                .category(category)
                .name(requestDto.getName())
                .description(requestDto.getDescription())
                .prompt(requestDto.getPrompt())
                .logPosition(requestDto.getLogPosition())
                .companyHeaderCenterText(requestDto.getCompanyHeaderCenterText())
                .documentSeparatorStyle(requestDto.getDocumentSeparatorStyle())
                .emailRecipients(requestDto.getEmailRecipients())
                .orders(preparedOrders)
                .logoFile(logoFile)
                .useMeetingOverview(false)
                .useMeetingContent(requestDto.getUseMeetingContentOrDefault())
                .useAuthor(getBooleanOrDefault(requestDto.getUseAuthor(), false))
                .useParticipants(getBooleanOrDefault(requestDto.getUseParticipants(), false))
                .useTitle(getBooleanOrDefault(requestDto.getUseTitle(), false))
                .useSummary(getBooleanOrDefault(requestDto.getUseSummary(), false))
                .useDecisions(getBooleanOrDefault(requestDto.getUseDecisions(), false))
                .useFutureSchedule(getBooleanOrDefault(requestDto.getUseFutureSchedule(), false))
                .useRemarks(requestDto.getUseRemarksOrDefault())
                .useMeetingDate(getBooleanOrDefault(requestDto.getUseMeetingDate(), false))
                .fieldsSchemaJson(requestDto.getFieldsSchemaJson())
                .fieldInstructionsJson(requestDto.getFieldInstructionsJson())
                .build();

        MinutesTemplate savedTemplate = templateRepository.save(template);

        // 6. Handle default template setting (if isDefault is true)
        if (Boolean.TRUE.equals(requestDto.getIsDefault())) {
            setOrCreateDefaultTemplate(company, companyId, savedTemplate);
        }

        // 7. Reload template with logo file to ensure it's eagerly loaded
        savedTemplate = templateRepository.findWithLogoFileByIdAndCompanyId(savedTemplate.getId(), companyId)
                .orElse(savedTemplate); // Fallback to original if reload fails

        // 8. Convert to DTO and return
        return toTemplateDto(savedTemplate, isTemplateDefault(savedTemplate.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public TemplateDto retrieve(Long userId, Long templateId) {
        // 1. Get company ID from user's active membership
        Long companyId = getCompanyIdFromUserInternal(userId);

        // 2. Validate template ownership (includes existence check)
        templateValidator.validateTemplateOwnership(templateId, companyId);

        // 3. Find template by ID and company ID with logo file (DB-level filtering)
        MinutesTemplate template = templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template not found. templateId=%s".formatted(templateId)));

        // 4. Convert to DTO and return
        return toTemplateDto(template, isTemplateDefault(template.getId()));
    }

    @Override
    public void delete(Long userId, Long templateId) {
        // 1. Get company ID from user's active membership
        Long companyId = getCompanyIdFromUserInternal(userId);

        // 2. Find and validate template ownership
        MinutesTemplate template = templateRepository.findByIdAndCompanyId(templateId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template not found. templateId=%s".formatted(templateId)));

        long companyTemplateCount = templateRepository.countByCompanyId(companyId);
        if (companyTemplateCount <= 1) {
            throw new ClientException(ErrorCode.TEMPLATE_LAST_DELETION_FORBIDDEN,
                    "Cannot delete the last template in company. companyId=%s, templateId=%s"
                            .formatted(companyId, templateId));
        }

        // 3. Delete logo file if exists
        if (template.getLogoFile() != null) {
            fileStorageService.deleteFile(template.getLogoFile().getId());
        }

        // 4. Remove from default templates if exists
        removeDefaultTemplateIfExists(templateId);

        // 5. Delete template
        templateRepository.delete(template);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TemplateDto> list(Long userId, String keyword, String departmentName, Pageable pageable) {
        return listInternal(userId, keyword, departmentName, null, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TemplateDto> list(Long userId, String keyword, String departmentName, Long categoryId, Pageable pageable) {
        return listInternal(userId, keyword, departmentName, categoryId, pageable);
    }

    private Page<TemplateDto> listInternal(Long userId, String keyword, String departmentName, Long categoryId,
            Pageable pageable) {
        // 1. Get company ID from user's active membership
        Long companyId = getCompanyIdFromUserInternal(userId);

        // 2. Validate page size
        validatePageSize(pageable);

        // 3. Validate sort fields
        validateSortFields(pageable);

        // 4. Call repository to find templates with filters
        Page<MinutesTemplate> templatePage = categoryId == null
                ? templateRepository.findAllWithFilters(companyId, keyword, departmentName, pageable)
                : templateRepository.findAllWithFilters(companyId, keyword, departmentName, categoryId, pageable);

        Set<Long> defaultTemplateIds = findDefaultTemplateIds(templatePage.getContent());

        // 5. Convert Page<MinutesTemplate> to Page<TemplateDto>
        return templatePage.map(template -> toTemplateDto(template, defaultTemplateIds.contains(template.getId())));
    }

    /**
     * Validates page size to prevent performance issues.
     * 
     * <p>
     * This method checks if the page size exceeds the maximum allowed value.
     * Throws BAD_REQUEST exception if page size is greater than MAX_PAGE_SIZE.
     * 
     * @param pageable Pageable object containing page size information (must not be
     *                 null)
     * @throws ClientException if page size exceeds the maximum allowed value
     */
    private void validatePageSize(Pageable pageable) {
        int pageSize = pageable.getPageSize();
        if (pageSize > MAX_PAGE_SIZE) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Page size exceeds maximum allowed value. pageSize=%d, maxPageSize=%d"
                            .formatted(pageSize, MAX_PAGE_SIZE));
        }
    }

    /**
     * Validates sort fields to prevent SQL injection and invalid field access.
     * 
     * <p>
     * This method checks if all sort fields in the Pageable are in the allowed
     * list.
     * Throws BAD_REQUEST exception if an invalid sort field is found.
     * 
     * @param pageable Pageable object containing sort information (must not be
     *                 null)
     * @throws ClientException if an invalid sort field is found
     */
    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return; // No sort specified, skip validation
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(
                                field, ALLOWED_SORT_FIELDS));
            }
        });
    }

    @Override
    public Long getCompanyIdFromUser(Long userId) {
        return getCompanyIdFromUserInternal(userId);
    }

    @Override
    public void updateLogoFileId(Long userId, Long templateId, Long logoFileId) {
        // 1. Get company ID from user's active membership
        Long companyId = getCompanyIdFromUserInternal(userId);

        // 2. Find and validate template ownership
        MinutesTemplate template = templateRepository.findByIdAndCompanyId(templateId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template not found. templateId=%s".formatted(templateId)));

        File logoFile = null;
        if (logoFileId != null) {
            logoFile = fileLifecycleService.requireAvailableFile(logoFileId, "Logo file");
        }

        // 4. Update template logo file
        template.setLogoFile(logoFile);
        templateRepository.save(template);
    }

    @Override
    public TemplateDto createWithLogoFile(Long userId, TemplateCreateRequestDto requestDto, MultipartFile logoFile) {
        // Step 1: Create template without logo file (to get templateId)
        TemplateDto templateDto = create(userId, requestDto);

        // Step 2: Handle logo file upload if provided
        if (logoFile != null && !logoFile.isEmpty()) {
            Long companyId = getCompanyIdFromUserInternal(userId);
            Long templateId = templateDto.getId();

            // Generate file path
            String originalFilename = logoFile.getOriginalFilename();
            String filePath = buildLogoFilePath(companyId, templateId, originalFilename);

            // Save file using FileStorageService
            FileDto fileDto = fileStorageService.saveFile(logoFile, filePath);
            Long logoFileId = fileDto.getId();

            // Step 3: Update template with logo file ID
            updateLogoFileId(userId, templateId, logoFileId);

            // Step 4: Retrieve updated template to return
            templateDto = retrieve(userId, templateId);
        }

        return templateDto;
    }

    @Override
    public TemplateDto update(Long userId, Long templateId, TemplateUpdateRequestDto requestDto,
            MultipartFile logoFile) {
        // Step 1: Get existing template to check for logo file
        // We need to retrieve it anyway to update, but here we need it early for logo
        // logic
        // To avoid double retrieval, we will move retrieval to core update logic
        // section
        // OR just accept the small inefficiency for cleaner separation.
        // Actually, retrieve() calls repo.findWithLogoFileByIdAndCompanyId.

        // Let's implement the logic linearly as merged.

        // 1. Get company from user's active membership
        Company company = getCompanyFromUser(userId);
        Long companyId = company.getId();

        // 2. Find and validate template ownership (with logo file)
        MinutesTemplate template = templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template not found. templateId=%s".formatted(templateId)));

        Long existingLogoFileId = (template.getLogoFile() != null) ? template.getLogoFile().getId() : null;

        // 3. Handle logo file update logic
        File logoFileEntity = template.getLogoFile(); // Default: Preserve existing

        if (logoFile != null && !logoFile.isEmpty()) {
            // New logo file provided
            if (existingLogoFileId != null) {
                fileStorageService.deleteFile(existingLogoFileId);
            }

            // Generate file path
            String originalFilename = logoFile.getOriginalFilename();
            String filePath = buildLogoFilePath(companyId, templateId, originalFilename);

            // Save new file using FileStorageService
            FileDto fileDto = fileStorageService.saveFile(logoFile, filePath);

            logoFileEntity = fileLifecycleService.requireAvailableFile(fileDto.getId(), "Logo file");
        }

        // Update template with the resolved logo file entity (Preserved or New)
        template.setLogoFile(logoFileEntity);

        if (Boolean.TRUE.equals(requestDto.getClearCategory())) {
            template.setCategory(null);
        } else if (requestDto.getCategoryId() != null) {
            template.setCategory(resolveCategory(companyId, requestDto.getCategoryId()));
        }

        // 5. Handle department (find or create if departmentName is provided/changed)
        Department department = template.getDepartment();
        boolean departmentChanged = false;

        // Check if departmentName is being updated
        if (requestDto.getDepartmentName() != null) {
            if (requestDto.getDepartmentName().isBlank()) {
                // Empty string means remove department (company-wide)
                department = null;
                departmentChanged = (template.getDepartment() != null);
            } else {
                // Find or create new department
                Optional<Department> departmentOptional = departmentRepository
                        .findByCompanyIdAndName(companyId, requestDto.getDepartmentName());

                if (departmentOptional.isPresent()) {
                    Department newDepartment = departmentOptional.get();
                    // Check if department actually changed
                    departmentChanged = (template.getDepartment() == null
                            || !template.getDepartment().getId().equals(newDepartment.getId()));
                    department = newDepartment;
                } else {
                    // Create new department
                    Department newDepartment = Department.builder()
                            .company(company)
                            .name(requestDto.getDepartmentName())
                            .isActive(true)
                            .build();
                    department = departmentRepository.save(newDepartment);
                    departmentChanged = true;
                }
            }
        }

        // 6. Validate template name uniqueness if name is being changed
        if (requestDto.getName() != null && !requestDto.getName().equals(template.getName())) {
            Long departmentId = department != null ? department.getId() : null;
            templateValidator.validateTemplateNameUniqueForUpdate(companyId, departmentId, requestDto.getName(),
                    templateId);
        }

        // 7. Update entity fields (only non-null fields)
        List<String> preparedOrders = templateValidator.prepareOrdersForPatch(requestDto.getOrders());
        updateTemplateFields(template, requestDto, department, departmentChanged, preparedOrders);

        MinutesTemplate savedTemplate = templateRepository.save(template);

        // 8. Handle default template setting
        if (requestDto.getIsDefault() != null) {
            if (Boolean.TRUE.equals(requestDto.getIsDefault())) {
                // Set as default template
                setOrCreateDefaultTemplate(company, companyId, savedTemplate);
            } else {
                // Remove from default templates if it was default
                removeDefaultTemplateIfExists(savedTemplate.getId());
            }
        }

        // 9. Reload template with logo file to ensure it's eagerly loaded
        // (Accessing getLogoFile() on savedTemplate might call lazy load if not
        // fetched, but findWithLogoFile... fetched it initially.
        // save() returns the entity. JPA might require refresh or reload if we modified
        // relationships significantly, but usually save returns managed entity.)
        // Original code reloaded it. Let's keep it safe.
        // 9. Reload logic removed as template is already loaded with logo file
        // savedTemplate =
        // templateRepository.findWithLogoFileByIdAndCompanyId(savedTemplate.getId(),
        // companyId)
        // .orElse(savedTemplate);

        // 10. Convert to DTO and return
        return toTemplateDto(savedTemplate, isTemplateDefault(savedTemplate.getId()));
    }

    private TemplateDto toTemplateDto(MinutesTemplate template, boolean isDefault) {
        TemplateDto dto = TemplateDto.of(template);
        dto.setIsDefault(isDefault);

        File logoFile = template.getLogoFile();
        if (!fileLifecycleService.isAvailable(logoFile)) {
            dto.setLogoFileId(null);
            dto.setLogoFileUrl(null);
            return dto;
        }

        dto.setLogoFileId(logoFile.getId());
        dto.setLogoFileUrl(fileStorageService.getMediaUrl(logoFile.getFilePath()));
        return dto;
    }

    private Boolean isTemplateDefault(Long templateId) {
        return defaultTemplateRepository.existsByTemplate_Id(templateId);
    }

    private Set<Long> findDefaultTemplateIds(Collection<MinutesTemplate> templates) {
        if (templates.isEmpty()) {
            return Collections.emptySet();
        }

        List<Long> templateIds = templates.stream()
                .map(MinutesTemplate::getId)
                .collect(Collectors.toList());

        Set<Long> defaultTemplateIds = defaultTemplateRepository.findTemplateIdsByTemplateIdIn(templateIds);
        if (defaultTemplateIds == null) {
            return Collections.emptySet();
        }
        return defaultTemplateIds;
    }

    /**
     * Builds the file path for template logo files.
     * 
     * @param companyId  Company ID (must not be null)
     * @param templateId Template ID (must not be null)
     * @param filename   Original filename (must not be null)
     * @return File path in format:
     *         companies/{companyId}/templates/{templateId}/logos/{filename}
     */
    private String buildLogoFilePath(Long companyId, Long templateId, String filename) {
        return "companies/%d/templates/%d/logos/%s".formatted(companyId, templateId, filename);
    }

    /**
     * Gets the company ID from the user's active membership.
     * 
     * <p>
     * This method retrieves the company ID from the user's active membership.
     * Throws UNAUTHORIZED exception if the user does not have an active membership.
     * 
     * @param userId User ID (must not be null)
     * @return Company ID from the user's active membership
     * @throws ClientException if the user does not have an active membership
     */
    private Long getCompanyIdFromUserInternal(Long userId) {
        return getCompanyFromUser(userId).getId();
    }

    /**
     * Gets the company from the user's active membership.
     * 
     * <p>
     * This method retrieves the company from the user's active membership.
     * Throws UNAUTHORIZED exception if the user does not have an active membership.
     * 
     * @param userId User ID (must not be null)
     * @return Company from the user's active membership
     * @throws ClientException if the user does not have an active membership
     */
    private Company getCompanyFromUser(Long userId) {
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)

                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));
        return membership.getCompany();
    }

    private void setOrCreateDefaultTemplate(Company company, Long companyId, MinutesTemplate template) {
        Optional<DefaultTemplate> existingDefault = defaultTemplateRepository.findByCompanyId(companyId);

        if (existingDefault.isPresent()) {
            // Update existing default template
            DefaultTemplate defaultTemplate = existingDefault.get();
            defaultTemplate.setDepartment(null);
            defaultTemplate.setTemplate(template);
            defaultTemplateRepository.save(defaultTemplate);
        } else {
            saveDefaultTemplateWithConflictRetry(company, companyId, template);
        }
    }

    private void saveDefaultTemplateWithConflictRetry(Company company, Long companyId,
            MinutesTemplate template) {
        DefaultTemplate newDefaultTemplate = DefaultTemplate.builder()
                .company(company)
                .department(null)
                .template(template)
                .build();

        try {
            defaultTemplateRepository.save(newDefaultTemplate);
        } catch (DataIntegrityViolationException exception) {
            Optional<DefaultTemplate> concurrentDefault = findDefaultTemplateByCompany(companyId);
            if (concurrentDefault.isEmpty()) {
                throw exception;
            }

            DefaultTemplate existingDefault = concurrentDefault.get();
            existingDefault.setDepartment(null);
            existingDefault.setTemplate(template);
            defaultTemplateRepository.save(existingDefault);
        }
    }

    private Optional<DefaultTemplate> findDefaultTemplateByCompany(Long companyId) {
        return defaultTemplateRepository.findByCompanyId(companyId);
    }

    private TemplateCategory resolveCategory(Long companyId, Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template category not found. categoryId=%s, companyId=%s"
                                .formatted(categoryId, companyId)));
    }

    /**
     * PATCH 요청 DTO를 기준으로 템플릿 엔티티를 부분 수정한다.
     *
     * <p>
     * 호출자/맥락: {@link #update(Long, Long, TemplateUpdateRequestDto, org.springframework.web.multipart.MultipartFile)}
     * 내부에서 부서/소유권 검증 이후 실제 필드 병합 단계로 호출된다.
     *
     * <p>
     * 데이터 흐름: Controller DTO -> Service DTO -> Validator 정규화(preparedOrders, alias 해석) -> Entity 필드 반영.
     *
     * <p>
     * 부작용: 전달된 non-null 값에 대해 엔티티 상태가 변경된다. null 값은 기존 값을 유지한다.
     *
     * <p>
     * 반환값: 반환값 없음.
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 PATCH의 핵심 규칙인 "보낸 값만 바꾼다"를 보장한다.
     * orders는 validator에서 create/patch 의미에 맞게 이미 정리된 값(preparedOrders)만 적용한다.
     * useMeetingOverview는 deprecated 정책에 따라 항상 false로 정규화되고,
     * useMeetingContent만 null 여부를 기준으로 병합된다.
     *
     * @param template 수정 대상 템플릿 엔티티 (null 불가)
     * @param requestDto 부분 수정 요청 DTO (null 불가)
     * @param department 부서 변경이 있을 때 적용할 부서 엔티티 (null 가능)
     * @param departmentChanged 부서 변경 여부
     * @param preparedOrders PATCH 의미를 반영해 정규화된 orders 값 (null이면 미변경)
     */
    private void updateTemplateFields(MinutesTemplate template, TemplateUpdateRequestDto requestDto,
            Department department, boolean departmentChanged, List<String> preparedOrders) {
        if (requestDto.getName() != null) {
            template.setName(requestDto.getName());
        }
        if (departmentChanged) {
            template.setDepartment(department);
        }
        if (requestDto.getDescription() != null) {
            template.setDescription(requestDto.getDescription());
        }
        if (requestDto.getPrompt() != null) {
            template.setPrompt(requestDto.getPrompt());
        }
        // Logo file handling is Done in update method directly

        if (requestDto.getLogPosition() != null) {
            template.setLogPosition(requestDto.getLogPosition());
        }
        if (requestDto.getCompanyHeaderCenterText() != null) {
            template.setCompanyHeaderCenterText(requestDto.getCompanyHeaderCenterText());
        }
        if (requestDto.getDocumentSeparatorStyle() != null) {
            template.setDocumentSeparatorStyle(requestDto.getDocumentSeparatorStyle());
        }
        if (requestDto.getEmailRecipients() != null) {
            template.setEmailRecipients(requestDto.getEmailRecipients());
        }
        if (preparedOrders != null) {
            template.setOrders(preparedOrders);
        }
        template.setUseMeetingOverview(false);
        if (requestDto.hasUseMeetingContent()) {
            template.setUseMeetingContent(requestDto.getUseMeetingContent());
        }
        if (requestDto.getUseAuthor() != null) {
            template.setUseAuthor(requestDto.getUseAuthor());
        }
        if (requestDto.getUseParticipants() != null) {
            template.setUseParticipants(requestDto.getUseParticipants());
        }
        if (requestDto.getUseTitle() != null) {
            template.setUseTitle(requestDto.getUseTitle());
        }
        if (requestDto.getUseSummary() != null) {
            template.setUseSummary(requestDto.getUseSummary());
        }
        if (requestDto.getUseDecisions() != null) {
            template.setUseDecisions(requestDto.getUseDecisions());
        }
        if (requestDto.getUseFutureSchedule() != null) {
            template.setUseFutureSchedule(requestDto.getUseFutureSchedule());
        }
        if (requestDto.hasUseRemarks()) {
            template.setUseRemarks(requestDto.getUseRemarks());
        }
        if (requestDto.getUseMeetingDate() != null) {
            template.setUseMeetingDate(requestDto.getUseMeetingDate());
        }
        if (requestDto.getFieldsSchemaJson() != null) {
            template.setFieldsSchemaJson(requestDto.getFieldsSchemaJson());
        }
        if (requestDto.getFieldInstructionsJson() != null) {
            template.setFieldInstructionsJson(requestDto.getFieldInstructionsJson());
        }
    }

    /**
     * Removes default template entries that reference the given template ID.
     * 
     * <p>
     * This method is called when a template is no longer set as default.
     * It finds all DefaultTemplate entries that reference the template and deletes
     * them.
     * 
     * @param templateId Template ID to remove from default templates (must not be
     *                   null)
     */
    private void removeDefaultTemplateIfExists(Long templateId) {
        List<DefaultTemplate> defaultTemplates = defaultTemplateRepository.findByTemplate_Id(templateId);
        if (!defaultTemplates.isEmpty()) {
            defaultTemplateRepository.deleteAll(defaultTemplates);
        }
    }

    /**
     * Returns the boolean value if not null, otherwise returns the default value.
     * 
     * <p>
     * This utility method safely handles null Boolean values by returning a default
     * value.
     * 
     * @param value        Boolean value (may be null)
     * @param defaultValue Default value to return if value is null
     * @return Boolean value if not null, otherwise default value
     */
    private Boolean getBooleanOrDefault(Boolean value, Boolean defaultValue) {
        return value != null ? value : defaultValue;
    }
}
