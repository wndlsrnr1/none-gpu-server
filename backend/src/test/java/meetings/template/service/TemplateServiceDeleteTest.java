package meetings.template.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.DefaultTemplate;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.template.repository.TemplateCategoryRepository;
import meetings.template.validator.TemplateValidator;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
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
 * Test class for validating delete business logic of
 * {@link TemplateServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for the delete method of the template
 * service
 * implementation class.
 * It tests the
 * {@link TemplateServiceImpl#delete(Long, Long)}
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
public class TemplateServiceDeleteTest {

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
        private Long templateId;
        private Company company;
        private Membership membership;
        private MinutesTemplate template;

        @BeforeEach
        public void setUp() {
                userId = 1L;
                companyId = 1L;
                templateId = 1L;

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
                template.setId(templateId);
                template.setCreatedAt(LocalDateTime.now());
                template.setUpdatedAt(LocalDateTime.now());

                when(fileLifecycleService.isAvailable(any(File.class)))
                                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(
                                                invocation.<File>getArgument(0).getStatus()));
        }

        /**
         * Tests the successful deletion of a template when no DefaultTemplate exists.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists in same
         * company, no DefaultTemplate exists</li>
         * <li><strong>When</strong>: Delete template</li>
         * <li><strong>Then</strong>: Template is deleted successfully, DefaultTemplate
         * repository is checked but no deletion occurs</li>
         * </ol>
         * 
         * <p>
         * This test verifies that when a template is deleted and no DefaultTemplate
         * references it,
         * only the template itself is deleted.
         */
        @Test
        void testDeleteTemplate_NoDefaultTemplate_Success() {
                // Given: Active membership exists, template exists, no DefaultTemplate exists
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.countByCompanyId(companyId))
                                .thenReturn(2L);
                when(defaultTemplateRepository.findByTemplate_Id(templateId))
                                .thenReturn(new ArrayList<>());
                doNothing().when(templateRepository).delete(any(MinutesTemplate.class));

                // When: Delete template
                templateService.delete(userId, templateId);

                // Then: Verify template deletion and DefaultTemplate check
                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findByIdAndCompanyId(templateId, companyId);
                verify(templateRepository, times(1)).countByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).findByTemplate_Id(templateId);
                verify(defaultTemplateRepository, times(0)).deleteAll(any());
                verify(templateRepository, times(1)).delete(template);
        }

        /**
         * Tests the successful deletion of a template when DefaultTemplate exists.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template exists in same
         * company, DefaultTemplate exists</li>
         * <li><strong>When</strong>: Delete template</li>
         * <li><strong>Then</strong>: Template and DefaultTemplate are both deleted
         * successfully</li>
         * </ol>
         * 
         * <p>
         * This test verifies that when a template is deleted and DefaultTemplate
         * references it,
         * both the template and DefaultTemplate are deleted to maintain referential
         * integrity.
         */
        @Test
        void testDeleteTemplate_WithDefaultTemplate_Success() {
                // Given: Active membership exists, template exists, DefaultTemplate exists
                DefaultTemplate defaultTemplate = DefaultTemplate.builder()
                                .company(company)
                                .department(null)
                                .template(template)
                                .build();
                defaultTemplate.setId(1L);
                List<DefaultTemplate> defaultTemplates = List.of(defaultTemplate);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.countByCompanyId(companyId))
                                .thenReturn(2L);
                when(defaultTemplateRepository.findByTemplate_Id(templateId))
                                .thenReturn(defaultTemplates);
                doNothing().when(defaultTemplateRepository).deleteAll(any());
                doNothing().when(templateRepository).delete(any(MinutesTemplate.class));

                // When: Delete template
                templateService.delete(userId, templateId);

                // Then: Verify both template and DefaultTemplate are deleted
                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findByIdAndCompanyId(templateId, companyId);
                verify(templateRepository, times(1)).countByCompanyId(companyId);
                verify(defaultTemplateRepository, times(1)).findByTemplate_Id(templateId);
                verify(defaultTemplateRepository, times(1)).deleteAll(defaultTemplates);
                verify(templateRepository, times(1)).delete(template);
        }

        @Test
        void testDeleteTemplate_LastTemplateInCompany_ThrowsBadRequest() {
                // Given: Active membership exists, template exists, only one template in company
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.of(template));
                when(templateRepository.countByCompanyId(companyId))
                                .thenReturn(1L);

                // When: Delete template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.delete(userId, templateId));

                // Then: business-specific exception thrown and no deletion happens
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_LAST_DELETION_FORBIDDEN);
                assertThat(exception.getMessage()).contains("Cannot delete the last template");
                verify(defaultTemplateRepository, never()).findByTemplate_Id(any());
                verify(templateRepository, never()).delete(any(MinutesTemplate.class));
        }

        /**
         * Tests the failure when template does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template does not
         * exist</li>
         * <li><strong>When</strong>: Delete template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code</li>
         * </ol>
         */
        @Test
        void testDeleteTemplate_TemplateNotFound() {
                // Given: Active membership exists, template does not exist
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.empty());

                // When: Delete template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.delete(userId, templateId));

                // Then: NOT_FOUND exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Template not found");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findByIdAndCompanyId(templateId, companyId);
                verify(defaultTemplateRepository, times(0)).findByTemplate_Id(any());
                verify(templateRepository, times(0)).delete(any());
        }

        /**
         * Tests the failure when template belongs to a different company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Active membership exists, template belongs to
         * different company</li>
         * <li><strong>When</strong>: Delete template by ID</li>
         * <li><strong>Then</strong>: ClientException is thrown with NOT_FOUND error
         * code (ownership validation is done by findByIdAndCompanyId)</li>
         * </ol>
         * 
         * <p>
         * This test verifies that templates from different companies cannot be deleted.
         * The ownership validation is performed by findByIdAndCompanyId which returns
         * empty
         * when the template belongs to a different company.
         */
        @Test
        void testDeleteTemplate_DifferentCompany() {
                // Given: Active membership exists, template belongs to different company
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(templateRepository.findByIdAndCompanyId(templateId, companyId))
                                .thenReturn(Optional.empty()); // Different company, so empty is returned

                // When: Delete template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.delete(userId, templateId));

                // Then: NOT_FOUND exception thrown (ownership validation)
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Template not found");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(1)).findByIdAndCompanyId(templateId, companyId);
                verify(defaultTemplateRepository, times(0)).findByTemplate_Id(any());
                verify(templateRepository, times(0)).delete(any());
        }

        /**
         * Tests the failure when user does not have an active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: No active membership exists for user</li>
         * <li><strong>When</strong>: Delete template</li>
         * <li><strong>Then</strong>: ClientException is thrown with UNAUTHORIZED error
         * code</li>
         * </ol>
         */
        @Test
        void testDeleteTemplate_NoActiveMembership() {
                // Given: No active membership exists
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When: Delete template
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateService.delete(userId, templateId));

                // Then: UNAUTHORIZED exception thrown
                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(templateRepository, times(0)).findByIdAndCompanyId(any(), any());
                verify(defaultTemplateRepository, times(0)).findByTemplate_Id(any());
                verify(templateRepository, times(0)).delete(any());
        }
}
