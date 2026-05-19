package meetings.admin.user.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.CompanyContextProvisioningService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test class for validating administrator company context backfill behavior.
 */
@ExtendWith(MockitoExtension.class)
class AdminCompanyContextBackfillServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private CompanyContextProvisioningService companyContextProvisioningService;

    @InjectMocks
    private AdminCompanyContextBackfillServiceImpl backfillService;

    @Test
    void backfillAdminCompanyContexts_ProvisionsOnlyAdministratorAccounts() {
        // Given: Existing administrator accounts without active memberships
        User firstAdmin = adminUser(1L, "first-admin@example.com");
        User secondAdmin = adminUser(2L, "second-admin@example.com");
        when(userRepository.findByTypeAndWithoutMembershipStatus(UserType.ADMIN, MembershipStatus.ACTIVE))
                .thenReturn(List.of(firstAdmin, secondAdmin));
        when(companyContextProvisioningService.ensureCompanyContext(firstAdmin)).thenReturn(10L);
        when(companyContextProvisioningService.ensureCompanyContext(secondAdmin)).thenReturn(20L);
        when(membershipRepository.findFirstByUserIdAndStatus(firstAdmin.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership(100L, firstAdmin, 10L)));
        when(membershipRepository.findFirstByUserIdAndStatus(secondAdmin.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership(200L, secondAdmin, 20L)));

        // When: Backfill company contexts
        int provisionedCount = backfillService.backfillAdminCompanyContexts();

        // Then: Every missing administrator account is passed through the provisioning boundary
        assertThat(provisionedCount).isEqualTo(2);
        verify(userRepository).findByTypeAndWithoutMembershipStatus(UserType.ADMIN, MembershipStatus.ACTIVE);
        verify(userRepository, never()).findByType(UserType.ADMIN);
        verify(companyContextProvisioningService).ensureCompanyContext(firstAdmin);
        verify(companyContextProvisioningService).ensureCompanyContext(secondAdmin);
        verify(membershipRepository).findFirstByUserIdAndStatus(firstAdmin.getId(), MembershipStatus.ACTIVE);
        verify(membershipRepository).findFirstByUserIdAndStatus(secondAdmin.getId(), MembershipStatus.ACTIVE);
    }

    private User adminUser(Long userId, String email) {
        User user = User.builder()
                .email(email)
                .username("Admin User")
                .password("encoded")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        user.setId(userId);
        return user;
    }

    private Membership membership(Long membershipId, User user, Long companyId) {
        Company company = Company.builder()
                .name("company-" + companyId)
                .build();
        company.setId(companyId);

        Membership membership = Membership.builder()
                .user(user)
                .company(company)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membership.setId(membershipId);
        return membership;
    }
}
