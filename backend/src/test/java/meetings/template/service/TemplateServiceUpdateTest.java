package meetings.template.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.DefaultTemplate;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.entity.TemplateCategory;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import meetings.template.validator.TemplateValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Test class for validating update business logic of
 * {@link TemplateServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for the update method of the template
 * service
 * implementation class.
 * It tests the
 * {@link TemplateServiceImpl#update(Long, Long, TemplateUpdateRequestDto)}
 * method.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * <li>Tests actual business requirements, not just test pass</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @MockBean}: Replaces repository with Mock object</li>
 * <li>{@code @Autowired}: Injects actual service implementation object</li>
 * <li>{@code @ContextConfiguration}: Registers implementation class in test
 * context</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { TemplateServiceImpl.class })
public class TemplateServiceUpdateTest {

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
        private TemplateValidator templateValidator;

        @MockBean
        private FileLifecycleService fileLifecycleService;

        @MockBean
        private meetings.storage.service.FileStorageService fileStorageService;

        @Autowired
        private TemplateService templateService;

        private Long userId;
        private Long companyId;
        private Long departmentId;
        private Long templateId;
        private Company company;
        private Department department;
        private Membership membership;
        private MinutesTemplate template;

        @BeforeEach
        public void setUp() {
                userId = 1L;
                companyId = 1L;
                departmentId = 1L;
                templateId = 1L;

                company = Company.builder()
                                .name("Test Company")
                                .build();
                company.setId(companyId);

                department = Department.builder()
                                .company(company)
                                .name("개발팀")
                                .isActive(true)
                                .build();
                department.setId(departmentId);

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
                                .prompt("기존 템플릿 유저 메시지")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .emailRecipients(new ArrayList<>())
                                .logoFile(null)
                                .useMeetingOverview(true)
                                .useMeetingContent(true)
                                .useAuthor(true)
                                .useParticipants(true)
                                .useTitle(true)
                                .useSummary(true)
                                .useDecisions(true)
                                .useFutureSchedule(true)
                                .useMeetingDate(true)
                                .fieldsSchemaJson(null)
                                .build();
                template.setId(templateId);
                template.setCreatedAt(LocalDateTime.now());
                template.setUpdatedAt(LocalDateTime.now());

                when(fileLifecycleService.isAvailable(any(File.class)))
                                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(
                                                invocation.<File>getArgument(0).getStatus()));
        }

        /**
         * Tests the successful update of a single field (name only).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists, only
         * name to update</li>
         * <li><strong>When</strong>: Update template with only name field</li>
         * <li><strong>Then</strong>: Only name is updated, other fields remain
         * unchanged</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_SingleField_Success() {
                // Given: Active membership exists, template exists, only name to update
                String newName = "업데이트된 프로젝트 회의";
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name(newName)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });
                doNothing().when(templateValidator).validateTemplateNameUniqueForUpdate(
                                eq(companyId), eq((Long) null), eq(newName), eq(templateId));

                // When: Update template with only name
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Only name is updated, other fields remain unchanged
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo(newName);
                assertThat(result.getDescription()).isEqualTo(template.getDescription());
                assertThat(result.getPrompt()).isEqualTo("기존 템플릿 유저 메시지");
                assertThat(result.getUseMeetingOverview()).isEqualTo(template.getUseMeetingOverview());
                assertThat(result.getCompanyId()).isEqualTo(companyId);

                verify(templateRepository, times(1)).findWithLogoFileByIdAndCompanyId(templateId, companyId);
                verify(templateValidator, times(1)).validateTemplateNameUniqueForUpdate(
                                eq(companyId), eq((Long) null), eq(newName), eq(templateId));
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        @Test
        @DisplayName("템플릿 수정 - 문서 회사정보와 구분선 스타일만 부분 수정한다")
        void testUpdateTemplate_DocumentDisplaySettings_Success() {
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));

                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                assertThat(template.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(template.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
                assertThat(result.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(result.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
        }

        @Test
        @DisplayName("템플릿 수정 - 같은 회사 카테고리로 변경한다")
        void testUpdateTemplate_CategoryChange_Success() {
                TemplateCategory category = TemplateCategory.builder()
                                .company(company)
                                .name("마플회의록")
                                .build();
                category.setId(7L);
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .categoryId(7L)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateCategoryRepository.findByIdAndCompanyId(7L, companyId)).thenReturn(Optional.of(category));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));

                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                assertThat(result.getCategoryId()).isEqualTo(7L);
                assertThat(result.getCategoryName()).isEqualTo("마플회의록");
                verify(templateCategoryRepository, times(1)).findByIdAndCompanyId(7L, companyId);
        }

        @Test
        @DisplayName("템플릿 수정 - clearCategory=true이면 기존 카테고리를 해제한다")
        void testUpdateTemplate_ClearCategory_Success() {
                TemplateCategory category = TemplateCategory.builder()
                                .company(company)
                                .name("마플회의록")
                                .build();
                category.setId(7L);
                template.setCategory(category);
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .clearCategory(true)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));

                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                assertThat(result.getCategoryId()).isNull();
                assertThat(result.getCategoryName()).isNull();
                verify(templateCategoryRepository, times(0)).findByIdAndCompanyId(any(), any());
        }

        /**
         * Tests the successful partial update of multiple fields.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists</li>
         * <li><strong>When</strong>: Update template with name, description,
         * useMeetingOverview</li>
         * <li><strong>Then</strong>: Only specified fields are updated, others remain
         * unchanged</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_PartialUpdate_MultipleFields_Success() {
                // Given: Active membership exists, template exists
                String newName = "업데이트된 프로젝트 회의";
                String newDescription = "업데이트된 설명";
                Boolean newUseMeetingOverview = false;

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name(newName)
                                .description(newDescription)
                                .useMeetingOverview(newUseMeetingOverview)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                doNothing().when(templateValidator).validateTemplateNameUniqueForUpdate(
                                eq(companyId), eq((Long) null), eq(newName), eq(templateId));

                // When: Update template with multiple fields
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Only specified fields are updated, others remain unchanged
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo(newName);
                assertThat(result.getDescription()).isEqualTo(newDescription);
                assertThat(result.getUseMeetingOverview()).isEqualTo(newUseMeetingOverview);
                assertThat(result.getUseAuthor()).isEqualTo(template.getUseAuthor()); // Unchanged
                assertThat(result.getUseParticipants()).isEqualTo(template.getUseParticipants()); // Unchanged

                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful update when template name remains the same.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists</li>
         * <li><strong>When</strong>: Update template with same name as existing</li>
         * <li><strong>Then</strong>: Update succeeds without name uniqueness
         * validation</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_SameName_NoValidation_Success() {
                // Given: Active membership exists, template exists
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name(template.getName()) // Same name as existing
                                .description("업데이트된 설명")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });

                // When: Update template with same name
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Update succeeds without name uniqueness validation
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo(template.getName());
                assertThat(result.getDescription()).isEqualTo("업데이트된 설명");

                // Name validation should not be called when name doesn't change
                verify(templateValidator, times(0)).validateTemplateNameUniqueForUpdate(
                                any(), any(), any(), any());
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful update when all fields are null (no update).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists</li>
         * <li><strong>When</strong>: Update template with all fields null</li>
         * <li><strong>Then</strong>: Template remains unchanged, update succeeds</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_AllFieldsNull_Success() {
                // Given: Active membership exists, template exists
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder().build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });

                // When: Update template with all fields null
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template remains unchanged
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo(template.getName());
                assertThat(result.getDescription()).isEqualTo(template.getDescription());
                assertThat(result.getUseMeetingOverview()).isEqualTo(template.getUseMeetingOverview());

                verify(templateValidator, times(0)).validateTemplateNameUniqueForUpdate(
                                any(), any(), any(), any());
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful update when use* fields are null (should preserve
         * existing values).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists with
         * use* fields set to true</li>
         * <li><strong>When</strong>: Update template with use* fields null</li>
         * <li><strong>Then</strong>: use* fields remain unchanged (not set to
         * false)</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_UseFieldsNull_PreservesExisting_Success() {
                // Given: Active membership exists, template exists with use* fields set to true
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name("업데이트된 이름")
                                .description("업데이트된 설명")
                                // use* fields are null (not provided)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });
                doNothing().when(templateValidator).validateTemplateNameUniqueForUpdate(
                                eq(companyId), eq((Long) null), eq("업데이트된 이름"), eq(templateId));

                // When: Update template with use* fields null
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: use* fields remain unchanged (not set to false)
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("업데이트된 이름");
                assertThat(result.getDescription()).isEqualTo("업데이트된 설명");
                assertThat(result.getUseMeetingOverview()).isEqualTo(template.getUseMeetingOverview()); // Preserved
                assertThat(result.getUseAuthor()).isEqualTo(template.getUseAuthor()); // Preserved
                assertThat(result.getUseParticipants()).isEqualTo(template.getUseParticipants()); // Preserved

                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        @Test
        void testUpdateTemplate_DeprecatedUseMeetingOverviewIsForcedFalse() {
                // Given
                template.setUseMeetingOverview(true);
                template.setUseMeetingContent(true);
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .useMeetingOverview(null)
                                .useMeetingContent(false)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateValidator.prepareOrdersForPatch(null)).thenReturn(null);
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));

                // When
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then
                assertThat(result.getUseMeetingOverview()).isFalse();
                assertThat(result.getUseMeetingContent()).isFalse();
        }

        @Test
        void testUpdateTemplate_UseMeetingContentNullPreservesValue_WhileOverviewForcedFalse() {
                // Given
                template.setUseMeetingOverview(true);
                template.setUseMeetingContent(true);
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .useMeetingOverview(null)
                                .useMeetingContent(null)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateValidator.prepareOrdersForPatch(null)).thenReturn(null);
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));

                // When
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then
                assertThat(result.getUseMeetingOverview()).isFalse();
                assertThat(result.getUseMeetingContent()).isTrue();
        }

        @Test
        void testUpdateTemplate_PatchOrdersValidList_ReplacesExistingOrders() {
                // Given
                template.setOrders(new ArrayList<>(List.of("기존 순서")));
                List<String> requestOrders = List.of("새 순서 A", "새 순서 B");

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .orders(requestOrders)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(templateValidator.prepareOrdersForPatch(requestOrders)).thenReturn(new ArrayList<>(requestOrders));

                // When
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then
                assertThat(result.getOrders()).containsExactly("새 순서 A", "새 순서 B");
                verify(templateValidator, times(1)).prepareOrdersForPatch(requestOrders);
        }

        @Test
        void testUpdateTemplate_PatchOrdersMissing_DoesNotUpdateExistingOrders() {
                // Given
                template.setOrders(new ArrayList<>(List.of("기존 순서")));
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder().build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(templateValidator.prepareOrdersForPatch(null)).thenReturn(null);

                // When
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then
                assertThat(result.getOrders()).containsExactly("기존 순서");
                verify(templateValidator, times(1)).prepareOrdersForPatch(null);
        }

        @Test
        void testUpdateTemplate_PatchOrdersEmptyArray_DoesNotUpdateExistingOrders() {
                // Given
                template.setOrders(new ArrayList<>(List.of("기존 순서")));
                List<String> emptyOrders = List.of();

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .orders(emptyOrders)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(templateValidator.prepareOrdersForPatch(emptyOrders)).thenReturn(null);

                // When
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then
                assertThat(result.getOrders()).containsExactly("기존 순서");
                verify(templateValidator, times(1)).prepareOrdersForPatch(emptyOrders);
        }

        /**
         * Tests the successful department change (department-specific → different
         * department).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Department-specific template exists, existing
         * department name provided</li>
         * <li><strong>When</strong>: Update template with different department
         * name</li>
         * <li><strong>Then</strong>: Template is moved to new department</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DepartmentChange_DifferentDepartment_Success() {
                // Given: Department-specific template exists, existing department name provided
                template.setDepartment(department);
                Department newDepartment = Department.builder()
                                .company(company)
                                .name("기획팀")
                                .isActive(true)
                                .build();
                newDepartment.setId(2L);

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .departmentName("기획팀")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(departmentRepository.findByCompanyIdAndName(companyId, "기획팀"))
                                .thenReturn(Optional.of(newDepartment));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });

                // When: Update template with different department
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template is moved to new department
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentId()).isEqualTo(newDepartment.getId());
                assertThat(result.getDepartmentName()).isEqualTo("기획팀");

                verify(departmentRepository, times(1)).findByCompanyIdAndName(companyId, "기획팀");
                verify(departmentRepository, times(0)).save(any(Department.class)); // Existing department
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful department removal (department-specific → company-wide).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Department-specific template exists</li>
         * <li><strong>When</strong>: Update template with blank department name</li>
         * <li><strong>Then</strong>: Template becomes company-wide (department =
         * null)</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DepartmentChange_RemoveDepartment_Success() {
                // Given: Department-specific template exists
                template.setDepartment(department);

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .departmentName("") // Empty string means remove department
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });

                // When: Update template with blank department name
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template becomes company-wide
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentId()).isNull();
                assertThat(result.getDepartmentName()).isNull();

                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful department change (company-wide → department-specific).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Company-wide template exists</li>
         * <li><strong>When</strong>: Update template with department name</li>
         * <li><strong>Then</strong>: Template becomes department-specific</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DepartmentChange_CompanyWideToDepartment_Success() {
                // Given: Company-wide template exists
                template.setDepartment(null);

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .departmentName("개발팀")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(departmentRepository.findByCompanyIdAndName(companyId, "개발팀"))
                                .thenReturn(Optional.of(department));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });

                // When: Update template with department name
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template becomes department-specific
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentId()).isEqualTo(departmentId);
                assertThat(result.getDepartmentName()).isEqualTo("개발팀");

                verify(departmentRepository, times(1)).findByCompanyIdAndName(companyId, "개발팀");
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful department creation (new department).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Company-wide template exists, non-existing
         * department name</li>
         * <li><strong>When</strong>: Update template with new department name</li>
         * <li><strong>Then</strong>: New department is created and template is moved to
         * it</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DepartmentChange_NewDepartment_Success() {
                // Given: Company-wide template exists, non-existing department name
                template.setDepartment(null);
                Department newDepartment = Department.builder()
                                .company(company)
                                .name("신규팀")
                                .isActive(true)
                                .build();
                newDepartment.setId(2L);

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .departmentName("신규팀")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(departmentRepository.findByCompanyIdAndName(companyId, "신규팀"))
                                .thenReturn(Optional.empty());
                when(departmentRepository.save(any(Department.class))).thenReturn(newDepartment);
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });

                // When: Update template with new department name
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: New department is created and template is moved to it
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentId()).isEqualTo(newDepartment.getId());
                assertThat(result.getDepartmentName()).isEqualTo("신규팀");

                verify(departmentRepository, times(1)).findByCompanyIdAndName(companyId, "신규팀");
                verify(departmentRepository, times(1)).save(any(Department.class));
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the validation failure when template name already exists in the scope.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template exists, another template with same name
         * exists in same scope</li>
         * <li><strong>When</strong>: Update template with duplicate name</li>
         * <li><strong>Then</strong>: ClientException is thrown with
         * TEMPLATE_NAME_DUPLICATE error code</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DuplicateName_ThrowsException() {
                // Given: Template exists, another template with same name exists in same scope
                String duplicateName = "중복된 이름";
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name(duplicateName)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                doThrow(new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE, "Template name already exists"))
                                .when(templateValidator).validateTemplateNameUniqueForUpdate(
                                                eq(companyId), eq((Long) null), eq(duplicateName), eq(templateId));

                // When & Then: ClientException is thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.update(userId, templateId, updateDto, null));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_NAME_DUPLICATE);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the validation failure when template name duplicates after department
         * change.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Department A template, department B has template
         * with same name</li>
         * <li><strong>When</strong>: Update template to move to department B with same
         * name</li>
         * <li><strong>Then</strong>: ClientException is thrown with
         * TEMPLATE_NAME_DUPLICATE error code</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DuplicateNameAfterDepartmentChange_ThrowsException() {
                // Given: Department A template, department B has template with same name
                template.setDepartment(department);
                Department departmentB = Department.builder()
                                .company(company)
                                .name("기획팀")
                                .isActive(true)
                                .build();
                departmentB.setId(2L);
                String duplicateName = "중복된 이름";

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .departmentName("기획팀")
                                .name(duplicateName)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(departmentRepository.findByCompanyIdAndName(companyId, "기획팀"))
                                .thenReturn(Optional.of(departmentB));
                doThrow(new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE, "Template name already exists"))
                                .when(templateValidator).validateTemplateNameUniqueForUpdate(
                                                eq(companyId), eq(departmentB.getId()), eq(duplicateName),
                                                eq(templateId));

                // When & Then: ClientException is thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.update(userId, templateId, updateDto, null));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_NAME_DUPLICATE);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful setting of default template (isDefault=true).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template exists, not a default template</li>
         * <li><strong>When</strong>: Update template with isDefault=true</li>
         * <li><strong>Then</strong>: Template is set as default template</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_SetDefault_Success() {
                // Given: Template exists, not a default template
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .isDefault(true)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.empty());

                // When: Update template with isDefault=true
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template is set as default template
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).save(any(DefaultTemplate.class));
        }

        @Test
        void testUpdateTemplate_SetDefault_DepartmentTemplateStoredAsCompanyDefault() {
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .isDefault(true)
                                .build();
                template.setDepartment(department);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(defaultTemplateRepository.findByCompanyId(companyId)).thenReturn(Optional.empty());

                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                ArgumentCaptor<DefaultTemplate> defaultTemplateCaptor = ArgumentCaptor.forClass(DefaultTemplate.class);
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).save(defaultTemplateCaptor.capture());
                assertThat(defaultTemplateCaptor.getValue().getDepartment()).isNull();
        }

        /**
         * Tests the successful replacement of existing default template
         * (isDefault=true).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template exists, another template is already
         * default</li>
         * <li><strong>When</strong>: Update template with isDefault=true</li>
         * <li><strong>Then</strong>: Existing default template is replaced</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_ReplaceDefaultTemplate_Success() {
                // Given: Template exists, another template is already default
                MinutesTemplate existingDefaultTemplate = MinutesTemplate.builder()
                                .company(company)
                                .department(null)
                                .name("기존 기본 템플릿")
                                .build();
                existingDefaultTemplate.setId(2L);

                DefaultTemplate existingDefault = DefaultTemplate.builder()
                                .company(company)
                                .department(department)
                                .template(existingDefaultTemplate)
                                .build();

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .isDefault(true)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.of(existingDefault));
                when(defaultTemplateRepository.save(any(DefaultTemplate.class))).thenAnswer(invocation -> {
                        DefaultTemplate saved = invocation.getArgument(0);
                        return saved;
                });

                // When: Update template with isDefault=true
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Existing default template is replaced
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).save(existingDefault);
                assertThat(existingDefault.getTemplate()).isEqualTo(template);
                assertThat(existingDefault.getDepartment()).isNull();
        }

        @Test
        void testUpdateTemplate_SetDefault_RetryOnScopeConflict_Success() {
                DefaultTemplate existingDefault = DefaultTemplate.builder()
                                .company(company)
                                .department(null)
                                .template(template)
                                .build();

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .isDefault(true)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.empty(), Optional.of(existingDefault));
                when(defaultTemplateRepository.save(any(DefaultTemplate.class)))
                                .thenThrow(new DataIntegrityViolationException("duplicate scope"))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(2)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(2)).save(any(DefaultTemplate.class));
                assertThat(existingDefault.getTemplate()).isEqualTo(template);
        }

        /**
         * Tests the successful removal from default templates (isDefault=false).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template exists and is set as default
         * template</li>
         * <li><strong>When</strong>: Update template with isDefault=false</li>
         * <li><strong>Then</strong>: Template is removed from default templates</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_RemoveDefaultTemplate_Success() {
                // Given: Template exists and is set as default template
                DefaultTemplate defaultTemplate = DefaultTemplate.builder()
                                .company(company)
                                .department(null)
                                .template(template)
                                .build();
                defaultTemplate.setId(1L);

                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .isDefault(false)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenAnswer(invocation -> {
                                        MinutesTemplate saved = template;
                                        return Optional.of(saved);
                                });
                when(defaultTemplateRepository.findByTemplate_Id(templateId))
                                .thenReturn(List.of(defaultTemplate));

                // When: Update template with isDefault=false
                TemplateDto result = templateService.update(userId, templateId, updateDto, null);

                // Then: Template is removed from default templates
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).findByTemplate_Id(templateId);
                verify(defaultTemplateRepository, times(1)).deleteAll(any(List.class));
        }

        /**
         * Tests the exception case when user has no active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has no active membership</li>
         * <li><strong>When</strong>: Update template request</li>
         * <li><strong>Then</strong>: ClientException is thrown with UNAUTHORIZED error
         * code</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_NoActiveMembership_ThrowsException() {
                // Given: User has no active membership
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name("업데이트된 이름")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When & Then: ClientException is thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.update(userId, templateId, updateDto, null));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                verify(templateRepository, times(0)).findWithLogoFileByIdAndCompanyId(any(), any());
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the exception case when template does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template ID does not exist</li>
         * <li><strong>When</strong>: Update template request</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_TemplateNotFound_ThrowsException() {
                // Given: Template ID does not exist
                Long nonExistentTemplateId = 999L;
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name("업데이트된 이름")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(nonExistentTemplateId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: ClientException is thrown (findWithLogoFileByIdAndCompanyId is
                // not called when template not found)
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.update(userId, nonExistentTemplateId, updateDto, null));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the exception case when template belongs to different company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template belongs to different company</li>
         * <li><strong>When</strong>: Update template request</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code (findWithLogoFileByIdAndCompanyId returns empty)</li>
         * </ol>
         */
        @Test
        void testUpdateTemplate_DifferentCompany_ThrowsException() {
                // Given: Template belongs to different company
                Long differentCompanyId = 999L;
                TemplateUpdateRequestDto updateDto = TemplateUpdateRequestDto.builder()
                                .name("업데이트된 이름")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                // findWithLogoFileByIdAndCompanyId returns empty when template belongs to
                // different company
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: ClientException is thrown (findWithLogoFileByIdAndCompanyId is
                // not called when template not found)
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.update(userId, templateId, updateDto, null));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }
}
