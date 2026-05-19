package meetings.accounts.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.global.event.UserSignedUpEvent;
import meetings.template.service.SignupTemplateInitializationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test class for validating company context provisioning behavior.
 */
@ExtendWith(MockitoExtension.class)
class CompanyContextProvisioningServiceImplTest {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SignupTemplateInitializationService signupTemplateInitializationService;

    @InjectMocks
    private CompanyContextProvisioningServiceImpl companyContextProvisioningService;

    @Test
    void ensureCompanyContext_ReturnsExistingCompanyWhenActiveMembershipExists() {
        // Given: User already has an active membership
        User user = adminUser(1L);
        Company company = company(10L);
        Membership membership = Membership.builder()
                .user(user)
                .company(company)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        // When: Ensure company context
        Long companyId = companyContextProvisioningService.ensureCompanyContext(user);

        // Then: Existing company is reused without side effects
        assertThat(companyId).isEqualTo(company.getId());
        verify(companyRepository, never()).save(any(Company.class));
        verify(membershipRepository, never()).save(any(Membership.class));
        verify(signupTemplateInitializationService, never()).initializeForCompany(any(Long.class));
        verify(eventPublisher, never()).publishEvent(any(UserSignedUpEvent.class));
    }

    @Test
    void ensureCompanyContext_CreatesCompanyMembershipAndInitializesSignupResourcesWhenMissing() {
        // Given: Administrator has no active membership
        User user = adminUser(1L);
        Company savedCompany = company(10L);
        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(companyRepository.save(any(Company.class))).thenReturn(savedCompany);
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When: Ensure company context
        Long companyId = companyContextProvisioningService.ensureCompanyContext(user);

        // Then: Company context and signup resources are created
        assertThat(companyId).isEqualTo(savedCompany.getId());

        ArgumentCaptor<Membership> membershipCaptor = ArgumentCaptor.forClass(Membership.class);
        verify(membershipRepository).save(membershipCaptor.capture());
        Membership savedMembership = membershipCaptor.getValue();
        assertThat(savedMembership.getUser()).isEqualTo(user);
        assertThat(savedMembership.getCompany()).isEqualTo(savedCompany);
        assertThat(savedMembership.getDepartment()).isNull();
        assertThat(savedMembership.getRole()).isEqualTo(MembershipRole.COMPANY_ADMIN);
        assertThat(savedMembership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);

        verify(signupTemplateInitializationService).initializeForCompany(savedCompany.getId());
        verify(eventPublisher).publishEvent(any(UserSignedUpEvent.class));
    }

    @Test
    void ensureCompanyContext_ContinuesWhenTemplateInitializationFails() {
        // Given: Signup template initialization fails after company context creation
        User user = adminUser(1L);
        Company savedCompany = company(10L);
        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(companyRepository.save(any(Company.class))).thenReturn(savedCompany);
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RuntimeException("template init failed"))
                .when(signupTemplateInitializationService).initializeForCompany(savedCompany.getId());

        // When: Ensure company context
        Long companyId = companyContextProvisioningService.ensureCompanyContext(user);

        // Then: Company context is still returned and signup event is still published
        assertThat(companyId).isEqualTo(savedCompany.getId());
        verify(eventPublisher).publishEvent(any(UserSignedUpEvent.class));
    }

    private User adminUser(Long userId) {
        User user = User.builder()
                .email("admin@example.com")
                .username("Admin User")
                .password("encoded")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        user.setId(userId);
        return user;
    }

    private Company company(Long companyId) {
        Company company = Company.builder()
                .name("company")
                .build();
        company.setId(companyId);
        return company;
    }
}
