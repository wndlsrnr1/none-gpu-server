package meetings.template.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.entity.TemplateCategory;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.template.service.model.TemplateCategoryCreateRequestDto;
import meetings.template.service.model.TemplateCategoryDto;
import meetings.template.service.model.TemplateCategoryUpdateRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { TemplateCategoryServiceImpl.class })
class TemplateCategoryServiceImplTest {

    @MockBean
    private TemplateCategoryRepository templateCategoryRepository;

    @MockBean
    private MinutesTemplateRepository minutesTemplateRepository;

    @MockBean
    private MembershipRepository membershipRepository;

    @Autowired
    private TemplateCategoryService templateCategoryService;

    private Long userId;
    private Long companyId;
    private Company company;
    private Membership membership;

    @BeforeEach
    void setUp() {
        userId = 1L;
        companyId = 10L;
        company = Company.builder()
                .name("Test Company")
                .build();
        company.setId(companyId);
        membership = Membership.builder()
                .company(company)
                .status(MembershipStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("카테고리 생성 - ACTIVE 멤버십의 회사로 저장한다")
    void createCategory_UsesActiveMembershipCompany() {
        TemplateCategoryCreateRequestDto requestDto = TemplateCategoryCreateRequestDto.builder()
                .name(" 마플회의록 ")
                .build();
        TemplateCategory savedCategory = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        savedCategory.setId(5L);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.existsByCompanyIdAndName(companyId, "마플회의록"))
                .thenReturn(false);
        when(templateCategoryRepository.save(any(TemplateCategory.class))).thenReturn(savedCategory);

        TemplateCategoryDto result = templateCategoryService.create(userId, requestDto);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getCompanyId()).isEqualTo(companyId);
        assertThat(result.getName()).isEqualTo("마플회의록");
        verify(templateCategoryRepository, times(1)).save(any(TemplateCategory.class));
    }

    @Test
    @DisplayName("카테고리 생성 - 회사 내 중복 이름은 409 예외를 던진다")
    void createCategory_DuplicateCompanyNameRaisesConflict() {
        TemplateCategoryCreateRequestDto requestDto = TemplateCategoryCreateRequestDto.builder()
                .name("마플회의록")
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.existsByCompanyIdAndName(companyId, "마플회의록"))
                .thenReturn(true);

        ClientException exception = assertThrows(ClientException.class,
                () -> templateCategoryService.create(userId, requestDto));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE);
    }

    @Test
    @DisplayName("카테고리 목록 - 인증 사용자 회사의 카테고리만 반환한다")
    void listCategories_ReturnsActiveMembershipCompanyCategories() {
        PageRequest pageable = PageRequest.of(0, 20);
        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        category.setId(5L);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByCompanyId(companyId, pageable))
                .thenReturn(new PageImpl<>(List.of(category), pageable, 1));

        Page<TemplateCategoryDto> result = templateCategoryService.list(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1L);
        assertThat(result.getContent()).extracting(TemplateCategoryDto::getName)
                .containsExactly("마플회의록");
    }

    @Test
    @DisplayName("카테고리 수정 - 이름을 trim하여 저장하고 수정된 카테고리를 반환한다")
    void updateCategory_TrimsNameAndReturnsUpdatedCategory() {
        Long categoryId = 5L;
        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        category.setId(categoryId);
        TemplateCategoryUpdateRequestDto requestDto = TemplateCategoryUpdateRequestDto.builder()
                .name("  운영 회의  ")
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.of(category));
        when(templateCategoryRepository.existsByCompanyIdAndNameAndIdNot(companyId, "운영 회의", categoryId))
                .thenReturn(false);

        TemplateCategoryDto result = templateCategoryService.update(userId, categoryId, requestDto);

        assertThat(result.getId()).isEqualTo(categoryId);
        assertThat(result.getName()).isEqualTo("운영 회의");
        assertThat(category.getName()).isEqualTo("운영 회의");
    }

    @Test
    @DisplayName("카테고리 수정 - 같은 ID의 기존 이름은 중복으로 보지 않는다")
    void updateCategory_SameCategoryNameDoesNotRaiseDuplicate() {
        Long categoryId = 5L;
        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        category.setId(categoryId);
        TemplateCategoryUpdateRequestDto requestDto = TemplateCategoryUpdateRequestDto.builder()
                .name("마플회의록")
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.of(category));
        when(templateCategoryRepository.existsByCompanyIdAndNameAndIdNot(companyId, "마플회의록", categoryId))
                .thenReturn(false);

        TemplateCategoryDto result = templateCategoryService.update(userId, categoryId, requestDto);

        assertThat(result.getName()).isEqualTo("마플회의록");
    }

    @Test
    @DisplayName("카테고리 수정 - 회사 내 다른 카테고리와 이름이 중복되면 409 예외를 던진다")
    void updateCategory_DuplicateNameRaisesConflict() {
        Long categoryId = 5L;
        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        category.setId(categoryId);
        TemplateCategoryUpdateRequestDto requestDto = TemplateCategoryUpdateRequestDto.builder()
                .name("사업제안")
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.of(category));
        when(templateCategoryRepository.existsByCompanyIdAndNameAndIdNot(companyId, "사업제안", categoryId))
                .thenReturn(true);

        ClientException exception = assertThrows(ClientException.class,
                () -> templateCategoryService.update(userId, categoryId, requestDto));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE);
    }

    @Test
    @DisplayName("카테고리 수정 - 없는 카테고리는 404 예외를 던진다")
    void updateCategory_NotFoundRaisesNotFound() {
        Long categoryId = 5L;
        TemplateCategoryUpdateRequestDto requestDto = TemplateCategoryUpdateRequestDto.builder()
                .name("사업제안")
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.empty());

        ClientException exception = assertThrows(ClientException.class,
                () -> templateCategoryService.update(userId, categoryId, requestDto));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    @DisplayName("카테고리 삭제 - 참조 양식은 카테고리를 해제하고 카테고리만 삭제한다")
    void deleteCategory_ClearsTemplateCategoriesBeforeDeletingCategory() {
        Long categoryId = 5L;
        TemplateCategory category = TemplateCategory.builder()
                .company(company)
                .name("마플회의록")
                .build();
        category.setId(categoryId);
        MinutesTemplate firstTemplate = MinutesTemplate.builder()
                .company(company)
                .category(category)
                .name("마케팅 회의")
                .description("마케팅 주간 회의")
                .logPosition(LogoPosition.TOP_LEFT)
                .build();
        MinutesTemplate secondTemplate = MinutesTemplate.builder()
                .company(company)
                .category(category)
                .name("영업 회의")
                .description("영업 제안 회의")
                .logPosition(LogoPosition.TOP_LEFT)
                .build();

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.of(category));
        when(minutesTemplateRepository.findByCompanyIdAndCategoryId(companyId, categoryId))
                .thenReturn(List.of(firstTemplate, secondTemplate));

        templateCategoryService.delete(userId, categoryId);

        assertThat(firstTemplate.getCategory()).isNull();
        assertThat(secondTemplate.getCategory()).isNull();
        verify(templateCategoryRepository, times(1)).delete(category);
    }

    @Test
    @DisplayName("카테고리 삭제 - 없는 카테고리는 404 예외를 던진다")
    void deleteCategory_NotFoundRaisesNotFound() {
        Long categoryId = 5L;

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateCategoryRepository.findByIdAndCompanyId(categoryId, companyId))
                .thenReturn(Optional.empty());

        ClientException exception = assertThrows(ClientException.class,
                () -> templateCategoryService.delete(userId, categoryId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }
}
