package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.global.event.UserSignedUpEvent;
import meetings.template.service.SignupTemplateInitializationService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/**
 * Service implementation that provisions the company context required by
 * company-scoped user APIs.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class CompanyContextProvisioningServiceImpl implements CompanyContextProvisioningService {

    private final CompanyRepository companyRepository;
    private final MembershipRepository membershipRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SignupTemplateInitializationService signupTemplateInitializationService;

    @Override
    public Long ensureCompanyContext(User user) {
        return membershipRepository
                .findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE)
                .map(membership -> membership.getCompany().getId())
                .orElseGet(() -> createCompanyContext(user));
    }

    private Long createCompanyContext(User user) {
        Company company = Company.builder()
                .name(UUID.randomUUID().toString())
                .build();
        Company savedCompany = companyRepository.save(company);

        Membership membership = Membership.builder()
                .user(user)
                .company(savedCompany)
                .department(null)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membershipRepository.save(membership);

        Long companyId = savedCompany.getId();
        Long userId = user.getId();
        initializeSignupTemplatesAfterCommit(userId, companyId);
        eventPublisher.publishEvent(new UserSignedUpEvent(this, userId, companyId));

        return companyId;
    }

    private void initializeSignupTemplatesAfterCommit(Long userId, Long companyId) {
        Runnable templateInitialization = () -> initializeSignupTemplates(userId, companyId);
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    templateInitialization.run();
                }
            });
            return;
        }

        templateInitialization.run();
    }

    private void initializeSignupTemplates(Long userId, Long companyId) {
        try {
            signupTemplateInitializationService.initializeForCompany(companyId);
        } catch (Exception exception) {
            log.error("Failed to initialize default signup template. userId={}, companyId={}",
                    userId, companyId, exception);
        }
    }
}
