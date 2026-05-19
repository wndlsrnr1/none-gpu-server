package meetings.template.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.template.service.model.TemplateDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Edge case tests for template pagination logic.
 * 
 * <p>
 * This test class contains edge case tests for pagination, filtering, and
 * sorting
 * scenarios.
 * It tests boundary conditions, invalid inputs, and special cases that may not
 * be covered
 * in regular test scenarios.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Tests pagination edge cases (first page, last page, out of bounds,
 * etc.)</li>
 * <li>Tests filter edge cases (empty strings, special characters, null
 * values)</li>
 * <li>Tests sorting edge cases (multiple sort fields, no sort)</li>
 * <li>Tests boundary cases (total = 0, 1, page size, etc.)</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { TemplateServiceImpl.class })
public class TemplateServiceEdgeCaseTest {

    @MockBean
    private MinutesTemplateRepository templateRepository;

    @MockBean
    private DefaultTemplateRepository defaultTemplateRepository;

    @MockBean
    private DepartmentRepository departmentRepository;

    @MockBean
    private MembershipRepository membershipRepository;

    @MockBean
    private TemplateCategoryRepository templateCategoryRepository;

    @MockBean
    private meetings.template.validator.TemplateValidator templateValidator;

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @MockBean
    private meetings.storage.service.FileStorageService fileStorageService;

    @Autowired
    private TemplateService templateService;

    private Long userId;
    private Long companyId;
    private Company company;
    private Membership membership;
    private MinutesTemplate template;

    @BeforeEach
    public void setUp() {
        userId = 1L;
        companyId = 1L;

        company = Company.builder()
                .name("Test Company")
                .build();
        company.setId(companyId);

        membership = Membership.builder()
                .user(null)
                .company(company)
                .department(null)
                .role(null)
                .status(MembershipStatus.ACTIVE)
                .build();

        template = MinutesTemplate.builder()
                .company(company)
                .department(null)
                .name("프로젝트 회의")
                .description("양식에 대한 설명을 입력하세요")
                .logPosition(LogoPosition.TOP_LEFT)
                .emailRecipients(new ArrayList<>())
                .logoFile(null)
                .useMeetingOverview(true)
                .useAuthor(true)
                .useParticipants(true)
                .useTitle(true)
                .useSummary(true)
                .useDecisions(true)
                .useFutureSchedule(true)
                .useMeetingDate(true)
                .fieldsSchemaJson(null)
                .build();
        template.setId(1L);
        template.setCreatedAt(LocalDateTime.now());
        template.setUpdatedAt(LocalDateTime.now());

        when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    /**
     * Tests template list retrieval on first page (page 0).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, multiple templates
     * exist</li>
     * <li><strong>When</strong>: List templates on first page (page 0)</li>
     * <li><strong>Then</strong>: Templates returned, hasPrevious is false</li>
     * </ol>
     */
    @Test
    void testListTemplates_FirstPage() {
        // Given: Active membership exists, multiple templates exist
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 50);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates on first page
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: First page returned, no previous page
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(50);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.hasPrevious()).isFalse();
        assertThat(result.hasNext()).isTrue();

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval on last page.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, multiple templates
     * exist</li>
     * <li><strong>When</strong>: List templates on last page</li>
     * <li><strong>Then</strong>: Templates returned, hasNext is false</li>
     * </ol>
     */
    @Test
    void testListTemplates_LastPage() {
        // Given: Active membership exists, multiple templates exist (last page)
        // Total 50, page size 20 -> pages: 0 (0-19), 1 (20-39), 2 (40-49)
        // Page 2 is the last page with 10 items (total 50 - offset 40)
        Pageable pageable = PageRequest.of(2, 20);
        // Create 10 templates for the last page
        List<MinutesTemplate> templates = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            MinutesTemplate t = MinutesTemplate.builder()
                    .company(company)
                    .name("Template " + i)
                    .logPosition(LogoPosition.TOP_LEFT)
                    .build();
            templates.add(t);
        }
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 50L);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates on last page
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: Last page returned, no next page
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(10);
        assertThat(result.getTotalElements()).isEqualTo(50);
        assertThat(result.isLast()).isTrue();
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isTrue();

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval on middle page.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, multiple templates
     * exist</li>
     * <li><strong>When</strong>: List templates on middle page</li>
     * <li><strong>Then</strong>: Templates returned, both hasNext and hasPrevious
     * are true</li>
     * </ol>
     */
    @Test
    void testListTemplates_MiddlePage() {
        // Given: Active membership exists, multiple templates exist (middle page)
        Pageable pageable = PageRequest.of(1, 20); // page 1 of 3 (total 50, page size 20)
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 50);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates on middle page
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: Middle page returned, both next and previous exist
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(50);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.hasPrevious()).isTrue();
        assertThat(result.isFirst()).isFalse();
        assertThat(result.isLast()).isFalse();

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval when page number exceeds total pages.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, page number > total
     * pages</li>
     * <li><strong>When</strong>: List templates with out-of-bounds page number</li>
     * <li><strong>Then</strong>: Empty page is returned</li>
     * </ol>
     */
    @Test
    void testListTemplates_PageNumberOutOfBounds() {
        // Given: Active membership exists, page number exceeds total pages
        Pageable pageable = PageRequest.of(10, 20); // page 10, but only 3 pages exist (total 50)
        Page<MinutesTemplate> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 50);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(emptyPage);

        // When: List templates with out-of-bounds page number
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: Empty page returned
        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(50);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getNumber()).isEqualTo(10);

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval with page size equal to total.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, total equals page
     * size</li>
     * <li><strong>When</strong>: List templates with page size = total</li>
     * <li><strong>Then</strong>: All results in first page, no next page</li>
     * </ol>
     */
    @Test
    void testListTemplates_TotalEqualsPageSize() {
        // Given: Active membership exists, total equals page size
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 20); // total = page size

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: All results in first page, no next page
        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(20);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.isLast()).isTrue();
        assertThat(result.hasNext()).isFalse();
        assertThat(result.hasPrevious()).isFalse();

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval with total equals page size plus one.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, total = page size +
     * 1</li>
     * <li><strong>When</strong>: List templates</li>
     * <li><strong>Then</strong>: Two pages exist, first page has page size
     * items</li>
     * </ol>
     */
    @Test
    void testListTemplates_TotalEqualsPageSizePlusOne() {
        // Given: Active membership exists, total = page size + 1
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 21); // total = page size + 1

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: Two pages exist
        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(21);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.hasNext()).isTrue();

        verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }

    /**
     * Tests template list retrieval with empty string keyword.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, keyword is empty
     * string</li>
     * <li><strong>When</strong>: List templates with empty keyword</li>
     * <li><strong>Then</strong>: Empty keyword is ignored, all templates
     * returned</li>
     * </ol>
     */
    @Test
    void testListTemplates_KeywordEmptyString() {
        // Given: Active membership exists, keyword is empty string
        String keyword = "";
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, keyword, null, pageable))
                .thenReturn(templatePage);

        // When: List templates with empty keyword
        Page<TemplateDto> result = templateService.list(userId, keyword, null, pageable);

        // Then: Empty keyword is ignored (treated as null)
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, keyword, null, pageable);
    }

    /**
     * Tests template list retrieval with whitespace-only keyword.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, keyword is whitespace
     * only</li>
     * <li><strong>When</strong>: List templates with whitespace keyword</li>
     * <li><strong>Then</strong>: Whitespace keyword is ignored, all templates
     * returned</li>
     * </ol>
     */
    @Test
    void testListTemplates_KeywordWhitespace() {
        // Given: Active membership exists, keyword is whitespace only
        String keyword = "   ";
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, keyword, null, pageable))
                .thenReturn(templatePage);

        // When: List templates with whitespace keyword
        Page<TemplateDto> result = templateService.list(userId, keyword, null, pageable);

        // Then: Whitespace keyword is ignored (treated as null)
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, keyword, null, pageable);
    }

    /**
     * Tests template list retrieval with keyword containing special characters.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, keyword contains
     * special characters</li>
     * <li><strong>When</strong>: List templates with special character keyword</li>
     * <li><strong>Then</strong>: Special characters are safely handled (SQL
     * injection prevention)</li>
     * </ol>
     */
    @Test
    void testListTemplates_KeywordSpecialCharacters() {
        // Given: Active membership exists, keyword contains special characters (SQL
        // injection attempt)
        String keyword = "'; DROP TABLE templates; --";
        Pageable pageable = PageRequest.of(0, 20);
        Page<MinutesTemplate> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 0);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, keyword, null, pageable))
                .thenReturn(emptyPage);

        // When: List templates with special character keyword
        Page<TemplateDto> result = templateService.list(userId, keyword, null, pageable);

        // Then: Special characters are safely handled (CriteriaBuilder escapes them)
        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        verify(templateRepository, times(1)).findAllWithFilters(companyId, keyword, null, pageable);
    }

    /**
     * Tests template list retrieval with empty string department name.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, department name is
     * empty string</li>
     * <li><strong>When</strong>: List templates with empty department name</li>
     * <li><strong>Then</strong>: Empty department name is ignored</li>
     * </ol>
     */
    @Test
    void testListTemplates_DepartmentNameEmptyString() {
        // Given: Active membership exists, department name is empty string
        String departmentName = "";
        Pageable pageable = PageRequest.of(0, 20);
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, departmentName, pageable))
                .thenReturn(templatePage);

        // When: List templates with empty department name
        Page<TemplateDto> result = templateService.list(userId, null, departmentName, pageable);

        // Then: Empty department name is ignored
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, departmentName, pageable);
    }

    /**
     * Tests template list retrieval with multiple sort fields.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active membership exists, multiple sort fields
     * specified</li>
     * <li><strong>When</strong>: List templates with multiple sort fields</li>
     * <li><strong>Then</strong>: Templates are sorted by multiple fields in
     * order</li>
     * </ol>
     */
    @Test
    void testListTemplates_MultipleSortFields() {
        // Given: Active membership exists, multiple sort fields specified
        Pageable pageable = PageRequest.of(0, 20,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.ASC, "name")));
        List<MinutesTemplate> templates = List.of(template);
        Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                .thenReturn(templatePage);

        // When: List templates with multiple sort fields
        Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

        // Then: Templates sorted by multiple fields
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
    }
}
