package meetings.template.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import meetings.template.service.model.TemplateCreateRequestDto;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link TemplateServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the template service
 * implementation class.
 * It tests the {@link TemplateServiceImpl} class which implements the
 * {@link TemplateService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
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
public class TemplateServiceTest {

        private final ObjectMapper objectMapper = new ObjectMapper();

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
        private Company company;
        private Department department;
        private Membership membership;
        private MinutesTemplate template;
        private TemplateCreateRequestDto requestDto;

        @BeforeEach
        public void setUp() {
                userId = 1L;
                companyId = 1L;
                departmentId = 1L;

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
                                .user(null) // User not needed for this test
                                .company(company)
                                .department(null)
                                .role(null) // Role not needed for this test
                                .status(MembershipStatus.ACTIVE)
                                .build();

                template = MinutesTemplate.builder()
                                .company(company)
                                .department(null)
                                .name("프로젝트 회의")
                                .description("양식에 대한 설명을 입력하세요")
                                .prompt("프로젝트 회의 유저 메시지")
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
                template.setId(1L);
                template.setCreatedAt(LocalDateTime.now());
                template.setUpdatedAt(LocalDateTime.now());

                requestDto = TemplateCreateRequestDto.builder()
                                .name("프로젝트 회의")
                                .description("양식에 대한 설명을 입력하세요")
                                .prompt("프로젝트 회의 유저 메시지")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .emailRecipients(new ArrayList<>())
                                .logoFileId(null)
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
                                .isDefault(false)
                                .build();

                when(fileLifecycleService.isAvailable(any(File.class)))
                                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(
                                                invocation.<File>getArgument(0).getStatus()));
        }

        /**
         * Tests the successful creation of a company-wide template.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, no department name</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: Company-wide template is created successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_CompanyWide_Success() {
                // Given: Active membership exists, no department name
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());

                // When: Create template
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Template created successfully
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("프로젝트 회의");
                assertThat(result.getPrompt()).isEqualTo("프로젝트 회의 유저 메시지");
                assertThat(result.getCompanyId()).isEqualTo(companyId);
                assertThat(result.getDepartmentId()).isNull();

                verify(membershipRepository, times(2)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateNameUnique(companyId, null, requestDto.getName());
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
                verify(defaultTemplateRepository, times(0)).findByCompanyId(any());
        }

        @Test
        @DisplayName("템플릿 생성 - 문서 회사정보와 구분선 스타일을 저장하고 응답한다")
        void testCreateTemplate_DocumentDisplaySettings_Success() {
                TemplateCreateRequestDto displayRequest = TemplateCreateRequestDto.builder()
                                .name("시안형 회의록")
                                .description("상세 페이지 시안용 템플릿")
                                .prompt("회의록 작성")
                                .logPosition(LogoPosition.TOP_CENTER)
                                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                                .useMeetingContent(true)
                                .useAuthor(true)
                                .useParticipants(true)
                                .useTitle(true)
                                .useSummary(true)
                                .useDecisions(true)
                                .useFutureSchedule(true)
                                .useMeetingDate(true)
                                .isDefault(false)
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, displayRequest.getName());
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        saved.setId(90L);
                        saved.setCreatedAt(LocalDateTime.now());
                        saved.setUpdatedAt(LocalDateTime.now());
                        template = saved;
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(90L, companyId))
                                .thenAnswer(invocation -> Optional.of(template));

                TemplateDto result = templateService.create(userId, displayRequest);

                ArgumentCaptor<MinutesTemplate> templateCaptor = ArgumentCaptor.forClass(MinutesTemplate.class);
                verify(templateRepository, atLeastOnce()).save(templateCaptor.capture());
                MinutesTemplate savedTemplate = templateCaptor.getAllValues().get(0);

                assertThat(savedTemplate.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(savedTemplate.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
                assertThat(result.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(result.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
        }

        @Test
        void testCreateTemplate_DeletedLogoFile_ThrowsNotFound() {
                // Given
                Long deletedLogoFileId = 200L;
                requestDto.setLogoFileId(deletedLogoFileId);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());
                when(fileLifecycleService.requireAvailableFile(deletedLogoFileId, "Logo file"))
                                .thenThrow(new ClientException(ErrorCode.NOT_FOUND,
                                                "Logo file not found. fileId=" + deletedLogoFileId));

                // When
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.create(userId, requestDto));

                // Then
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                verify(templateRepository, never()).save(any(MinutesTemplate.class));
        }

        @Test
        void testCreateTemplate_PreservesFieldInstructionsJson() {
                ObjectNode fieldInstructionsJson = objectMapper.createObjectNode();
                fieldInstructionsJson.put("useSummary", "결론 기준으로 정리");
                requestDto.setFieldInstructionsJson(fieldInstructionsJson);

                template.setFieldInstructionsJson(fieldInstructionsJson);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());

                TemplateDto result = templateService.create(userId, requestDto);

                assertThat(result.getFieldInstructionsJson()).isEqualTo(fieldInstructionsJson);
        }

        /**
         * Tests the successful creation of a department-specific template with existing
         * department.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, existing department
         * name</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: Template is created for existing department
         * successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_ExistingDepartment_Success() {
                // Given: Active membership exists, existing department name
                requestDto.setDepartmentName("개발팀");
                template.setDepartment(department);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByCompanyIdAndName(companyId, "개발팀"))
                                .thenReturn(Optional.of(department));
                when(templateRepository.existsByCompanyIdAndDepartmentIdAndName(companyId, departmentId,
                                requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, departmentId,
                                requestDto.getName());

                // When: Create template
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Template created successfully for existing department
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentId()).isEqualTo(departmentId);
                assertThat(result.getDepartmentName()).isEqualTo("개발팀");

                verify(departmentRepository, times(1)).findByCompanyIdAndName(companyId, "개발팀");
                verify(departmentRepository, times(0)).save(any(Department.class));
                verify(templateValidator, times(1)).validateTemplateNameUnique(companyId, departmentId,
                                requestDto.getName());
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        @Test
        @DisplayName("템플릿 생성 - 같은 회사 카테고리를 연결하고 응답에 카테고리 정보를 포함한다")
        void testCreateTemplate_WithCompanyCategory_Success() {
                TemplateCategory category = TemplateCategory.builder()
                                .company(company)
                                .name("마플회의록")
                                .build();
                category.setId(7L);
                requestDto.setCategoryId(7L);
                template.setCategory(category);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());
                when(templateCategoryRepository.findByIdAndCompanyId(7L, companyId)).thenReturn(Optional.of(category));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> {
                        MinutesTemplate saved = invocation.getArgument(0);
                        saved.setId(1L);
                        return saved;
                });
                when(templateRepository.findWithLogoFileByIdAndCompanyId(1L, companyId))
                                .thenReturn(Optional.of(template));

                TemplateDto result = templateService.create(userId, requestDto);

                assertThat(result.getCategoryId()).isEqualTo(7L);
                assertThat(result.getCategoryName()).isEqualTo("마플회의록");
                verify(templateCategoryRepository, times(1)).findByIdAndCompanyId(7L, companyId);
        }

        /**
         * Tests the successful creation of a department-specific template with new
         * department.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, non-existing department
         * name</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: New department is created and template is created
         * successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_NewDepartment_Success() {
                // Given: Active membership exists, non-existing department name
                requestDto.setDepartmentName("신규팀");
                Department newDepartment = Department.builder()
                                .company(company)
                                .name("신규팀")
                                .isActive(true)
                                .build();
                newDepartment.setId(2L);
                template.setDepartment(newDepartment);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByCompanyIdAndName(companyId, "신규팀"))
                                .thenReturn(Optional.empty());
                when(departmentRepository.save(any(Department.class))).thenReturn(newDepartment);
                when(templateRepository.existsByCompanyIdAndDepartmentIdAndName(companyId, 2L, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                doNothing().when(templateValidator).validateTemplateNameUnique(eq(companyId), eq(2L),
                                eq(requestDto.getName()));

                // When: Create template
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: New department created and template created successfully
                assertThat(result).isNotNull();
                assertThat(result.getDepartmentName()).isEqualTo("신규팀");

                verify(departmentRepository, times(1)).findByCompanyIdAndName(companyId, "신규팀");
                verify(departmentRepository, times(1)).save(any(Department.class));
                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the successful setting of default template for company-wide scope.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, isDefault=true</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: Company-wide default template is set
         * successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_SetDefault_CompanyWide_Success() {
                // Given: Active membership exists, isDefault=true
                requestDto.setIsDefault(true);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.empty());
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());

                // When: Create template with isDefault=true
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Default template set successfully
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).save(any(DefaultTemplate.class));
        }

        /**
         * Tests the successful setting of default template for department-specific
         * scope.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, department name,
         * isDefault=true</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: Department-specific default template is set
         * successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_SetDefault_DepartmentSpecific_Success() {
                // Given: Active membership exists, department name, isDefault=true
                requestDto.setDepartmentName("개발팀");
                requestDto.setIsDefault(true);
                template.setDepartment(department);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByCompanyIdAndName(companyId, "개발팀"))
                                .thenReturn(Optional.of(department));
                when(templateRepository.existsByCompanyIdAndDepartmentIdAndName(companyId, departmentId,
                                requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.empty());
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, departmentId,
                                requestDto.getName());

                // When: Create template with isDefault=true
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Default template set successfully
                assertThat(result).isNotNull();
                ArgumentCaptor<DefaultTemplate> defaultTemplateCaptor = ArgumentCaptor.forClass(DefaultTemplate.class);
                verify(defaultTemplateRepository, times(1)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).save(defaultTemplateCaptor.capture());
                assertThat(defaultTemplateCaptor.getValue().getDepartment()).isNull();
        }

        /**
         * Tests the successful update of existing default template.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Existing default template exists,
         * isDefault=true</li>
         * <li><strong>When</strong>: Create new template request</li>
         * <li><strong>Then</strong>: Existing default template is updated with new
         * template</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_UpdateDefaultTemplate_Success() {
                // Given: Existing default template exists, isDefault=true
                requestDto.setIsDefault(true);
                DefaultTemplate existingDefault = DefaultTemplate.builder()
                                .company(company)
                                .department(department)
                                .template(template)
                                .build();
                existingDefault.setId(1L);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(template.getId(), companyId))
                                .thenReturn(Optional.of(template));
                when(defaultTemplateRepository.findByCompanyId(companyId))
                                .thenReturn(Optional.of(existingDefault));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());

                // When: Create new template with isDefault=true
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Existing default template is updated
                assertThat(result).isNotNull();
                verify(defaultTemplateRepository, times(1)).findByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).save(existingDefault);
                assertThat(existingDefault.getTemplate()).isEqualTo(template);
                assertThat(existingDefault.getDepartment()).isNull();
        }

        /**
         * Tests the validation failure when template name already exists in
         * company-wide scope.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template with same name exists in company
         * scope</li>
         * <li><strong>When</strong>: Create template with same name</li>
         * <li><strong>Then</strong>: ClientException is thrown with
         * TEMPLATE_NAME_DUPLICATE error code</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_DuplicateName_CompanyWide() {
                // Given: Template with same name exists in company scope
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doThrow(new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE,
                                "Template name already exists in the company scope. companyId=%s, departmentId=null, name=%s"
                                                .formatted(companyId, requestDto.getName())))
                                .when(templateValidator)
                                .validateTemplateNameUnique(companyId, null, requestDto.getName());

                // When: Create template with duplicate name
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.create(userId, requestDto));

                // Then: TEMPLATE_NAME_DUPLICATE exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_NAME_DUPLICATE);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the validation failure when template name already exists in department
         * scope.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Template with same name exists in department
         * scope</li>
         * <li><strong>When</strong>: Create template with same name</li>
         * <li><strong>Then</strong>: ClientException is thrown with
         * TEMPLATE_NAME_DUPLICATE error code</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_DuplicateName_DepartmentSpecific() {
                // Given: Template with same name exists in department scope
                requestDto.setDepartmentName("개발팀");

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByCompanyIdAndName(companyId, "개발팀"))
                                .thenReturn(Optional.of(department));
                doThrow(new ClientException(ErrorCode.TEMPLATE_NAME_DUPLICATE,
                                "Template name already exists in the department scope. companyId=%s, departmentId=%s, name=%s"
                                                .formatted(companyId, departmentId, requestDto.getName())))
                                .when(templateValidator)
                                .validateTemplateNameUnique(companyId, departmentId, requestDto.getName());

                // When: Create template with duplicate name
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.create(userId, requestDto));

                // Then: TEMPLATE_NAME_DUPLICATE exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_NAME_DUPLICATE);
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the failure when user does not have an active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User does not have active membership</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: ClientException is thrown with UNAUTHORIZED error
         * code</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_NoActiveMembership() {
                // Given: User does not have active membership
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When: Create template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.create(userId, requestDto));

                // Then: UNAUTHORIZED exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");
                verify(templateRepository, times(0)).save(any(MinutesTemplate.class));
        }

        /**
         * Tests the default value handling for use* fields when they are null.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Request with null use* fields</li>
         * <li><strong>When</strong>: Create template request</li>
         * <li><strong>Then</strong>: Default value false is applied and template is
         * created successfully</li>
         * </ol>
         */
        @Test
        void testCreateTemplate_UseFieldsDefaultValue_Success() {
                // Given: Request with null use* fields
                requestDto.setUseMeetingOverview(null);
                requestDto.setUseMeetingContent(null);
                requestDto.setUseAuthor(null);
                requestDto.setUseParticipants(null);
                requestDto.setUseTitle(null);
                requestDto.setUseSummary(null);
                requestDto.setUseDecisions(null);
                requestDto.setUseFutureSchedule(null);
                requestDto.setUseMeetingDate(null);

                template.setUseMeetingOverview(false);
                template.setUseMeetingContent(false);
                template.setUseAuthor(false);
                template.setUseParticipants(false);
                template.setUseTitle(false);
                template.setUseSummary(false);
                template.setUseDecisions(false);
                template.setUseFutureSchedule(false);
                template.setUseMeetingDate(false);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.existsByCompanyIdAndDepartmentIsNullAndName(companyId, requestDto.getName()))
                                .thenReturn(false);
                when(templateRepository.save(any(MinutesTemplate.class))).thenReturn(template);
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());

                // When: Create template
                TemplateDto result = templateService.create(userId, requestDto);

                // Then: Default values applied and template created successfully
                assertThat(result).isNotNull();
                assertThat(result.getUseMeetingOverview()).isFalse();
                assertThat(result.getUseMeetingContent()).isFalse();
                assertThat(result.getUseAuthor()).isFalse();
                assertThat(result.getUseParticipants()).isFalse();
                assertThat(result.getUseTitle()).isFalse();
                assertThat(result.getUseSummary()).isFalse();
                assertThat(result.getUseDecisions()).isFalse();
                assertThat(result.getUseFutureSchedule()).isFalse();
                assertThat(result.getUseMeetingDate()).isFalse();

                verify(templateRepository, times(1)).save(any(MinutesTemplate.class));
        }

        @Test
        void testCreateTemplate_UseMeetingContentDoesNotMutateUseMeetingOverview() {
                // Given
                requestDto.setUseMeetingOverview(null);
                requestDto.setUseMeetingContent(true);
                template.setUseMeetingOverview(false);
                template.setUseMeetingContent(true);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());
                when(templateValidator.prepareOrdersForCreate(requestDto.getOrders())).thenReturn(new ArrayList<>());
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(any(Long.class), eq(companyId)))
                                .thenReturn(Optional.of(template));

                // When
                TemplateDto result = templateService.create(userId, requestDto);

                // Then
                ArgumentCaptor<MinutesTemplate> templateCaptor = ArgumentCaptor.forClass(MinutesTemplate.class);
                verify(templateRepository).save(templateCaptor.capture());
                assertThat(templateCaptor.getValue().getUseMeetingOverview()).isFalse();
                assertThat(templateCaptor.getValue().getUseMeetingContent()).isTrue();
                assertThat(result.getUseMeetingOverview()).isFalse();
                assertThat(result.getUseMeetingContent()).isTrue();
        }

        @Test
        void testCreateTemplate_Orders_PersistedAndMappedInResult() {
                // Given
                List<String> rawOrders = List.of("  회의 개요  ", "결정 사항");
                List<String> normalizedOrders = List.of("회의 개요", "결정 사항");
                requestDto.setOrders(rawOrders);
                template.setOrders(new ArrayList<>(normalizedOrders));

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateNameUnique(companyId, null, requestDto.getName());
                when(templateValidator.prepareOrdersForCreate(rawOrders)).thenReturn(new ArrayList<>(normalizedOrders));
                when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(any(Long.class), eq(companyId)))
                                .thenReturn(Optional.of(template));

                // When
                TemplateDto result = templateService.create(userId, requestDto);

                // Then
                ArgumentCaptor<MinutesTemplate> templateCaptor = ArgumentCaptor.forClass(MinutesTemplate.class);
                verify(templateRepository).save(templateCaptor.capture());
                assertThat(templateCaptor.getValue().getOrders()).containsExactly("회의 개요", "결정 사항");
                assertThat(result.getOrders()).containsExactly("회의 개요", "결정 사항");
                verify(templateValidator).prepareOrdersForCreate(rawOrders);
        }

        /**
         * Tests the successful retrieval of a template by ID.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists in same
         * company</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: Template is retrieved successfully</li>
         * </ol>
         */
        @Test
        void testRetrieveTemplate_Success() {
                // Given: Active membership exists, template exists in same company
                Long templateId = 1L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateOwnership(templateId, companyId);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));

                // When: Retrieve template
                TemplateDto result = templateService.retrieve(userId, templateId);

                // Then: Template retrieved successfully
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(templateId);
                assertThat(result.getName()).isEqualTo("프로젝트 회의");
                assertThat(result.getCompanyId()).isEqualTo(companyId);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(1)).findWithLogoFileByIdAndCompanyId(templateId, companyId);
        }

        @Test
        void testRetrieveTemplate_HidesDeletedLogoFile() {
                // Given: Active membership exists and template references a soft-deleted logo
                Long templateId = 1L;
                File deletedLogoFile = logoFile(300L, "companies/1/templates/1/logos/deleted.png", FileStatus.DELETED);
                template.setLogoFile(deletedLogoFile);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateOwnership(templateId, companyId);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));

                // When: Retrieve template
                TemplateDto result = templateService.retrieve(userId, templateId);

                // Then: Deleted logo metadata is not exposed to clients
                assertThat(result.getLogoFileId()).isNull();
                assertThat(result.getLogoFileUrl()).isNull();
                verify(fileStorageService, never()).getMediaUrl(any());
        }

        /**
         * Tests the successful retrieval of a department-specific template.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, department-specific
         * template exists in same company</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: Department-specific template is retrieved
         * successfully</li>
         * </ol>
         * 
         * <p>
         * This test verifies that department-specific templates can be retrieved
         * successfully.
         * Company-level security is applied, not department-level.
         */
        @Test
        void testRetrieveTemplate_DepartmentSpecific_Success() {
                // Given: Active membership exists, department-specific template exists
                Long templateId = 2L;
                MinutesTemplate departmentTemplate = MinutesTemplate.builder()
                                .company(company)
                                .department(department)
                                .name("부서별 템플릿")
                                .description("부서별 템플릿 설명")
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
                departmentTemplate.setId(templateId);
                departmentTemplate.setCreatedAt(LocalDateTime.now());
                departmentTemplate.setUpdatedAt(LocalDateTime.now());

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateOwnership(templateId, companyId);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(departmentTemplate));

                // When: Retrieve template
                TemplateDto result = templateService.retrieve(userId, templateId);

                // Then: Department-specific template retrieved successfully
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(templateId);
                assertThat(result.getName()).isEqualTo("부서별 템플릿");
                assertThat(result.getCompanyId()).isEqualTo(companyId);
                assertThat(result.getDepartmentId()).isEqualTo(departmentId);
                assertThat(result.getDepartmentName()).isEqualTo("개발팀");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(1)).findWithLogoFileByIdAndCompanyId(templateId, companyId);
        }

        /**
         * Tests the successful retrieval of a company-wide template.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, company-wide template
         * exists (department is null)</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: Company-wide template is retrieved
         * successfully</li>
         * </ol>
         * 
         * <p>
         * This test verifies that company-wide templates (department is null) can be
         * retrieved successfully.
         * Company-level security is applied.
         */
        @Test
        void testRetrieveTemplate_CompanyWide_Success() {
                // Given: Active membership exists, company-wide template exists
                Long templateId = 3L;
                MinutesTemplate companyWideTemplate = MinutesTemplate.builder()
                                .company(company)
                                .department(null)
                                .name("회사 전체 템플릿")
                                .description("회사 전체 템플릿 설명")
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
                companyWideTemplate.setId(templateId);
                companyWideTemplate.setCreatedAt(LocalDateTime.now());
                companyWideTemplate.setUpdatedAt(LocalDateTime.now());

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateOwnership(templateId, companyId);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(companyWideTemplate));

                // When: Retrieve template
                TemplateDto result = templateService.retrieve(userId, templateId);

                // Then: Company-wide template retrieved successfully
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(templateId);
                assertThat(result.getName()).isEqualTo("회사 전체 템플릿");
                assertThat(result.getCompanyId()).isEqualTo(companyId);
                assertThat(result.getDepartmentId()).isNull();
                assertThat(result.getDepartmentName()).isNull();

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(1)).findWithLogoFileByIdAndCompanyId(templateId, companyId);
        }

        /**
         * Tests the failure when template does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template does not
         * exist</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code</li>
         * </ol>
         */
        @Test
        void testRetrieveTemplate_TemplateNotFound() {
                // Given: Active membership exists, template does not exist
                Long templateId = 999L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doThrow(new ClientException(ErrorCode.FORBIDDEN,
                                "Template not found or does not belong to the company. templateId=%s, companyId=%s"
                                                .formatted(templateId, companyId)))
                                .when(templateValidator).validateTemplateOwnership(templateId, companyId);

                // When: Retrieve template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.retrieve(userId, templateId));

                // Then: FORBIDDEN exception thrown (from validator)
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                assertThat(exception.getMessage()).contains("Template not found or does not belong to the company");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(0)).findByIdAndCompanyId(any(), any());
        }

        /**
         * Tests the failure when template belongs to a different company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template belongs to
         * different company</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with FORBIDDEN error
         * code</li>
         * </ol>
         */
        @Test
        void testRetrieveTemplate_DifferentCompany() {
                // Given: Active membership exists, template belongs to different company
                Long templateId = 1L;
                Long otherCompanyId = 2L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doThrow(new ClientException(ErrorCode.FORBIDDEN,
                                "Template not found or does not belong to the company. templateId=%s, companyId=%s"
                                                .formatted(templateId, companyId)))
                                .when(templateValidator).validateTemplateOwnership(templateId, companyId);

                // When: Retrieve template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.retrieve(userId, templateId));

                // Then: FORBIDDEN exception thrown (from validator)
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                assertThat(exception.getMessage()).contains("Template not found or does not belong to the company");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(0)).findByIdAndCompanyId(any(), any());
        }

        /**
         * Tests the failure when user does not have an active membership during
         * retrieval.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User does not have active membership</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with UNAUTHORIZED error
         * code</li>
         * </ol>
         */
        @Test
        void testRetrieveTemplate_NoActiveMembership() {
                // Given: User does not have active membership
                Long templateId = 1L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When: Retrieve template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.retrieve(userId, templateId));

                // Then: UNAUTHORIZED exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(0)).findById(any());
        }

        /**
         * Tests the failure when repository returns empty after validator passes.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Validator passes but repository returns empty
         * (concurrency/timing issue)</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code</li>
         * </ol>
         * 
         * <p>
         * This test verifies that even if validator passes, if repository returns
         * empty,
         * NOT_FOUND exception is thrown. This can happen due to concurrency issues or
         * timing.
         */
        @Test
        void testRetrieveTemplate_RepositoryEmptyAfterValidatorPass() {
                // Given: Validator passes but repository returns empty
                Long templateId = 1L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doNothing().when(templateValidator).validateTemplateOwnership(templateId, companyId);
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.empty());

                // When: Retrieve template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.retrieve(userId, templateId));

                // Then: NOT_FOUND exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Template not found");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(1)).findWithLogoFileByIdAndCompanyId(templateId, companyId);
        }

        /**
         * Tests that validator is called before repository to optimize performance.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Validator fails validation</li>
         * <li><strong>When</strong>: Retrieve template by ID</li>
         * <li><strong>Then</strong>: Validator is called first, repository is not
         * called</li>
         * </ol>
         * 
         * <p>
         * This test verifies the validation order: validator is called before
         * repository.
         * If validator fails, repository should not be called, optimizing performance.
         */
        @Test
        void testRetrieveTemplate_ValidatorCalledBeforeRepository() {
                // Given: Validator fails validation
                Long templateId = 1L;
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                doThrow(new ClientException(ErrorCode.FORBIDDEN,
                                "Template not found or does not belong to the company. templateId=%s, companyId=%s"
                                                .formatted(templateId, companyId)))
                                .when(templateValidator).validateTemplateOwnership(templateId, companyId);

                // When: Retrieve template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.retrieve(userId, templateId));

                // Then: Validator called first, repository not called
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                assertThat(exception.getMessage()).contains("Template not found or does not belong to the company");

                // Verify order: membership -> validator -> (repository not called)
                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateValidator, times(1)).validateTemplateOwnership(templateId, companyId);
                verify(templateRepository, times(0)).findByIdAndCompanyId(any(), any());
        }

        /**
         * Tests successful template list retrieval with pagination.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, templates exist in same
         * company</li>
         * <li><strong>When</strong>: List templates with pagination</li>
         * <li><strong>Then</strong>: Paginated template list is returned
         * successfully</li>
         * </ol>
         */
        @Test
        void testListTemplates_Success() {
                // Given: Active membership exists, templates exist
                Pageable pageable = PageRequest.of(0, 20);
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(templatePage);

                // When: List templates
                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                // Then: Templates retrieved successfully
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getTotalElements()).isEqualTo(1);
                assertThat(result.getContent().get(0).getId()).isEqualTo(template.getId());
                assertThat(result.getContent().get(0).getName()).isEqualTo("프로젝트 회의");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
        }

        @Test
        void testListTemplates_DefaultProjection_UsesSingleBulkLookup() {
                Pageable pageable = PageRequest.of(0, 20);
                MinutesTemplate secondTemplate = MinutesTemplate.builder()
                                .company(company)
                                .department(null)
                                .name("기획 회의")
                                .description("양식 설명")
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
                secondTemplate.setId(2L);

                Page<MinutesTemplate> templatePage = new PageImpl<>(List.of(template, secondTemplate), pageable, 2);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(templatePage);
                when(defaultTemplateRepository.findTemplateIdsByTemplateIdIn(List.of(1L, 2L)))
                                .thenReturn(Set.of(1L));

                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(2);
                assertThat(result.getContent().get(0).getIsDefault()).isTrue();
                assertThat(result.getContent().get(1).getIsDefault()).isFalse();

                verify(defaultTemplateRepository, times(1)).findTemplateIdsByTemplateIdIn(List.of(1L, 2L));
                verify(defaultTemplateRepository, never()).existsByTemplate_Id(any(Long.class));
        }

        @Test
        void testListTemplates_ExposesOnlyAvailableLogoFiles() {
                // Given: One template has an available logo and one references a deleted logo
                Pageable pageable = PageRequest.of(0, 20);
                File availableLogoFile = logoFile(301L, "companies/1/templates/1/logos/available.png",
                                FileStatus.AVAILABLE);
                File deletedLogoFile = logoFile(302L, "companies/1/templates/2/logos/deleted.png",
                                FileStatus.DELETED);
                template.setLogoFile(availableLogoFile);

                MinutesTemplate deletedLogoTemplate = MinutesTemplate.builder()
                                .company(company)
                                .name("삭제된 로고 템플릿")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .emailRecipients(new ArrayList<>())
                                .logoFile(deletedLogoFile)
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
                deletedLogoTemplate.setId(2L);

                Page<MinutesTemplate> templatePage = new PageImpl<>(List.of(template, deletedLogoTemplate), pageable, 2);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(templatePage);
                when(defaultTemplateRepository.findTemplateIdsByTemplateIdIn(List.of(1L, 2L)))
                                .thenReturn(Set.of());
                when(fileStorageService.getMediaUrl("companies/1/templates/1/logos/available.png"))
                                .thenReturn("/media/companies/1/templates/1/logos/available.png");

                // When: List templates
                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                // Then: Available logo is exposed and deleted logo is hidden
                assertThat(result.getContent().get(0).getLogoFileId()).isEqualTo(301L);
                assertThat(result.getContent().get(0).getLogoFileUrl())
                                .isEqualTo("/media/companies/1/templates/1/logos/available.png");
                assertThat(result.getContent().get(1).getLogoFileId()).isNull();
                assertThat(result.getContent().get(1).getLogoFileUrl()).isNull();
                verify(fileStorageService, times(1)).getMediaUrl("companies/1/templates/1/logos/available.png");
                verify(fileStorageService, never()).getMediaUrl("companies/1/templates/2/logos/deleted.png");
        }

        /**
         * Tests template list retrieval with keyword search.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, templates exist
         * matching keyword</li>
         * <li><strong>When</strong>: List templates with keyword filter</li>
         * <li><strong>Then</strong>: Only templates matching keyword are returned</li>
         * </ol>
         */
        @Test
        void testListTemplates_WithKeyword() {
                // Given: Active membership exists, templates exist matching keyword
                String keyword = "프로젝트";
                Pageable pageable = PageRequest.of(0, 20);
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, keyword, null, pageable))
                                .thenReturn(templatePage);

                // When: List templates with keyword
                Page<TemplateDto> result = templateService.list(userId, keyword, null, pageable);

                // Then: Templates matching keyword retrieved
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, keyword, null, pageable);
        }

        /**
         * Tests template list retrieval with department name filter.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, templates exist for
         * department</li>
         * <li><strong>When</strong>: List templates with department name filter</li>
         * <li><strong>Then</strong>: Only templates for the department are
         * returned</li>
         * </ol>
         */
        @Test
        void testListTemplates_WithDepartmentName() {
                // Given: Active membership exists, templates exist for department
                String departmentName = "개발팀";
                Pageable pageable = PageRequest.of(0, 20);
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, departmentName, pageable))
                                .thenReturn(templatePage);

                // When: List templates with department name filter
                Page<TemplateDto> result = templateService.list(userId, null, departmentName, pageable);

                // Then: Templates for department retrieved
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, null, departmentName, pageable);
        }

        /**
         * Tests template list retrieval with both keyword and department name filters.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, templates exist
         * matching both filters</li>
         * <li><strong>When</strong>: List templates with keyword and department name
         * filters</li>
         * <li><strong>Then</strong>: Only templates matching both filters are
         * returned</li>
         * </ol>
         */
        @Test
        void testListTemplates_WithKeywordAndDepartmentName() {
                // Given: Active membership exists, templates exist matching both filters
                String keyword = "프로젝트";
                String departmentName = "개발팀";
                Pageable pageable = PageRequest.of(0, 20);
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, keyword, departmentName, pageable))
                                .thenReturn(templatePage);

                // When: List templates with both filters
                Page<TemplateDto> result = templateService.list(userId, keyword, departmentName, pageable);

                // Then: Templates matching both filters retrieved
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, keyword, departmentName, pageable);
        }

        /**
         * Tests template list retrieval with sorting.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, templates exist, valid
         * sort field</li>
         * <li><strong>When</strong>: List templates with sorting</li>
         * <li><strong>Then</strong>: Templates are returned sorted by the specified
         * field</li>
         * </ol>
         */
        @Test
        void testListTemplates_WithSorting() {
                // Given: Active membership exists, templates exist, valid sort field
                Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"));
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(templatePage);

                // When: List templates with sorting
                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                // Then: Templates retrieved with sorting
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
        }

        /**
         * Tests template list retrieval with invalid sort field.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, invalid sort field</li>
         * <li><strong>When</strong>: List templates with invalid sort field</li>
         * <li><strong>Then</strong>: ClientException is thrown with BAD_REQUEST error
         * code</li>
         * </ol>
         */
        @Test
        void testListTemplates_InvalidSortField() {
                // Given: Active membership exists, invalid sort field
                Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "invalidField"));

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));

                // When & Then: Should throw ClientException
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.list(userId, null, null, pageable));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                assertThat(exception.getMessage()).contains("Invalid sort field");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(0)).findAllWithFilters(any(), any(), any(), any());
        }

        /**
         * Tests template list retrieval with page size exceeding maximum.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, page size > 100</li>
         * <li><strong>When</strong>: List templates with page size exceeding
         * maximum</li>
         * <li><strong>Then</strong>: BAD_REQUEST exception is thrown</li>
         * </ol>
         */
        @Test
        void testListTemplates_PageSizeExceedsMaximum() {
                // Given: Active membership exists, page size > 100
                Pageable pageable = PageRequest.of(0, 101);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));

                // When & Then: Should throw ClientException
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.list(userId, null, null, pageable));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                assertThat(exception.getMessage()).contains("Page size exceeds maximum allowed value");
                assertThat(exception.getMessage()).contains("pageSize=101");
                assertThat(exception.getMessage()).contains("maxPageSize=100");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(0)).findAllWithFilters(any(), any(), any(), any());
        }

        /**
         * Tests template list retrieval with page size equal to maximum.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, page size = 100</li>
         * <li><strong>When</strong>: List templates with page size equal to
         * maximum</li>
         * <li><strong>Then</strong>: Templates retrieved successfully</li>
         * </ol>
         */
        @Test
        void testListTemplates_PageSizeEqualsMaximum() {
                // Given: Active membership exists, page size = 100
                Pageable pageable = PageRequest.of(0, 100);
                List<MinutesTemplate> templates = List.of(template);
                Page<MinutesTemplate> templatePage = new PageImpl<>(templates, pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(templatePage);

                // When: List templates with page size = 100
                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                // Then: Templates retrieved successfully
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getTotalElements()).isEqualTo(1);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
        }

        /**
         * Tests template list retrieval when user does not have an active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User does not have active membership</li>
         * <li><strong>When</strong>: List templates</li>
         * <li><strong>Then</strong>: ClientException is thrown with UNAUTHORIZED error
         * code</li>
         * </ol>
         */
        @Test
        void testListTemplates_NoActiveMembership() {
                // Given: User does not have active membership
                Pageable pageable = PageRequest.of(0, 20);
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When: List templates
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.list(userId, null, null, pageable));

                // Then: UNAUTHORIZED exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(0)).findAllWithFilters(any(), any(), any(), any());
        }

        /**
         * Tests template list retrieval with empty results.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, no templates match
         * filters</li>
         * <li><strong>When</strong>: List templates</li>
         * <li><strong>Then</strong>: Empty page is returned</li>
         * </ol>
         */
        @Test
        void testListTemplates_EmptyResults() {
                // Given: Active membership exists, no templates match filters
                Pageable pageable = PageRequest.of(0, 20);
                Page<MinutesTemplate> emptyPage = new PageImpl<>(new ArrayList<>(), pageable, 0);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findAllWithFilters(companyId, null, null, pageable))
                                .thenReturn(emptyPage);

                // When: List templates
                Page<TemplateDto> result = templateService.list(userId, null, null, pageable);

                // Then: Empty page returned
                assertThat(result).isNotNull();
                assertThat(result.getContent()).isEmpty();
                assertThat(result.getTotalElements()).isEqualTo(0);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findAllWithFilters(companyId, null, null, pageable);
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

        @Test
        void testUpdateTemplate_HidesPreservedDeletedLogoFile() {
                // Given: Existing template references a deleted logo and no new logo is uploaded
                Long templateId = 1L;
                File deletedLogoFile = logoFile(303L, "companies/1/templates/1/logos/deleted.png", FileStatus.DELETED);
                template.setLogoFile(deletedLogoFile);
                TemplateUpdateRequestDto updateRequest = TemplateUpdateRequestDto.builder()
                                .description("updated")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.save(template)).thenReturn(template);

                // When: Update template while preserving existing logo relation
                TemplateDto result = templateService.update(userId, templateId, updateRequest, null);

                // Then: Deleted logo remains hidden in the response projection
                assertThat(result.getLogoFileId()).isNull();
                assertThat(result.getLogoFileUrl()).isNull();
                verify(fileStorageService, never()).getMediaUrl(any());
        }

        private File logoFile(Long id, String filePath, FileStatus status) {
                File file = File.builder()
                                .filePath(filePath)
                                .sizeBytes(10L)
                                .extension("png")
                                .status(status)
                                .build();
                file.setId(id);
                return file;
        }
}
