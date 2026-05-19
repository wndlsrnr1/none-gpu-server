package meetings.admin.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.CompanyContextProvisioningService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service implementation that repairs legacy administrator accounts without a
 * company context.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AdminCompanyContextBackfillServiceImpl implements AdminCompanyContextBackfillService {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final CompanyContextProvisioningService companyContextProvisioningService;

    @Override
    public int backfillAdminCompanyContexts() {
        List<User> administratorsWithoutActiveMembership = userRepository
                .findByTypeAndWithoutMembershipStatus(UserType.ADMIN, MembershipStatus.ACTIVE);
        administratorsWithoutActiveMembership.forEach(this::backfillAdminCompanyContext);
        return administratorsWithoutActiveMembership.size();
    }

    private void backfillAdminCompanyContext(User administrator) {
        Long companyId = companyContextProvisioningService.ensureCompanyContext(administrator);
        Long membershipId = membershipRepository
                .findFirstByUserIdAndStatus(administrator.getId(), MembershipStatus.ACTIVE)
                .map(Membership::getId)
                .orElse(null);

        log.info("Admin company context backfilled. userId={}, companyId={}, membershipId={}",
                administrator.getId(), companyId, membershipId);
    }
}
