package meetings.wallet.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.Company;
import meetings.accounts.repository.CompanyRepository;
import meetings.wallet.policy.WalletStoragePolicy;
import meetings.wallet.service.WalletStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduler component for storage billing recalculation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "APP_MODE", havingValue = "scheduler")
public class StorageBillingScheduler {

    private final CompanyRepository companyRepository;
    private final WalletStoragePolicy walletStoragePolicy;
    private final WalletStorageService walletStorageService;

    @Scheduled(
            cron = "${wallet.storage.billing-cron:0 10 3 * * ?}",
            zone = "${wallet.storage.billing-zone:Asia/Seoul}"
    )
    public void recalculateSubscribedStorageUsage() {
        log.info("Starting daily storage billing recalculation");

        try {
            List<Company> companies = companyRepository.findAll();
            int processedCount = processSubscribedCompanies(companies);

            log.info("Completed daily storage billing recalculation. processed={}", processedCount);
        } catch (Exception e) {
            log.error("Failed to execute daily storage billing recalculation", e);
        }
    }

    private int processSubscribedCompanies(List<Company> companies) {
        int processedCount = 0;
        for (Company company : companies) {
            Long companyId = company.getId();
            if (walletStoragePolicy.isSubscribed(companyId) && processSubscribedCompany(companyId)) {
                processedCount++;
            }
        }
        return processedCount;
    }

    private boolean processSubscribedCompany(Long companyId) {
        try {
            walletStorageService.recalculateAndDeductStorage(companyId);
            log.debug("Recalculated storage for subscribed company. companyId={}", companyId);
            return true;
        } catch (Exception e) {
            log.error("Failed to recalculate storage for company. companyId={}", companyId, e);
            return false;
        }
    }
}
