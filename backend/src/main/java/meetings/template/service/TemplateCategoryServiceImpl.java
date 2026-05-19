package meetings.template.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.MinutesTemplate;
import meetings.template.entity.TemplateCategory;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.template.service.model.TemplateCategoryCreateRequestDto;
import meetings.template.service.model.TemplateCategoryDto;
import meetings.template.service.model.TemplateCategoryUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TemplateCategoryServiceImpl implements TemplateCategoryService {

    private final TemplateCategoryRepository templateCategoryRepository;
    private final MinutesTemplateRepository minutesTemplateRepository;
    private final MembershipRepository membershipRepository;

    @Override
    public TemplateCategoryDto create(Long userId, TemplateCategoryCreateRequestDto requestDto) {
        Company company = getCompanyFromUser(userId);
        String categoryName = requestDto.getName().trim();

        if (templateCategoryRepository.existsByCompanyIdAndName(company.getId(), categoryName)) {
            throw new ClientException(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE,
                    "Template category name already exists. companyId=%s, name=%s"
                            .formatted(company.getId(), categoryName));
        }

        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name(categoryName)
                .build();
        TemplateCategory savedCategory = templateCategoryRepository.save(category);
        return TemplateCategoryDto.of(savedCategory);
    }

    @Override
    public TemplateCategoryDto update(Long userId, Long categoryId, TemplateCategoryUpdateRequestDto requestDto) {
        Company company = getCompanyFromUser(userId);
        TemplateCategory category = findCategoryInCompany(categoryId, company.getId());
        String categoryName = requestDto.getName().trim();

        if (templateCategoryRepository.existsByCompanyIdAndNameAndIdNot(company.getId(), categoryName, categoryId)) {
            throw new ClientException(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE,
                    "Template category name already exists. companyId=%s, name=%s, categoryId=%s"
                            .formatted(company.getId(), categoryName, categoryId));
        }

        category.setName(categoryName);
        return TemplateCategoryDto.of(category);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TemplateCategoryDto> list(Long userId, Pageable pageable) {
        Company company = getCompanyFromUser(userId);
        return templateCategoryRepository.findByCompanyId(company.getId(), pageable)
                .map(TemplateCategoryDto::of);
    }

    @Override
    public void delete(Long userId, Long categoryId) {
        Company company = getCompanyFromUser(userId);
        TemplateCategory category = findCategoryInCompany(categoryId, company.getId());
        List<MinutesTemplate> templates = minutesTemplateRepository.findByCompanyIdAndCategoryId(
                company.getId(), categoryId);

        templates.forEach(template -> template.setCategory(null));
        minutesTemplateRepository.saveAll(templates);
        templateCategoryRepository.delete(category);
    }

    private Company getCompanyFromUser(Long userId) {
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));
        return membership.getCompany();
    }

    private TemplateCategory findCategoryInCompany(Long categoryId, Long companyId) {
        return templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Template category not found. categoryId=%s, companyId=%s"
                                .formatted(categoryId, companyId)));
    }
}
