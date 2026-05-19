package meetings.wallet.scheduler;

import meetings.accounts.entity.Company;
import meetings.accounts.repository.CompanyRepository;
import meetings.wallet.policy.WalletStoragePolicy;
import meetings.wallet.service.WalletStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageBillingSchedulerTest {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private WalletStoragePolicy walletStoragePolicy;

    @Mock
    private WalletStorageService walletStorageService;

    private StorageBillingScheduler storageBillingScheduler;

    @BeforeEach
    void setUp() {
        storageBillingScheduler = new StorageBillingScheduler(
                companyRepository,
                walletStoragePolicy,
                walletStorageService);
    }

    @Test
    @DisplayName("recalculateSubscribedStorageUsage recalculates subscribed companies only")
    void recalculateSubscribedStorageUsage_RecalculatesSubscribedCompaniesOnly() {
        // Given
        Company subscribed = company(1L);
        Company nonSubscribed = company(2L);

        when(companyRepository.findAll()).thenReturn(List.of(subscribed, nonSubscribed));
        when(walletStoragePolicy.isSubscribed(1L)).thenReturn(true);
        when(walletStoragePolicy.isSubscribed(2L)).thenReturn(false);

        // When
        storageBillingScheduler.recalculateSubscribedStorageUsage();

        // Then
        verify(walletStorageService).recalculateAndDeductStorage(1L);
        verify(walletStorageService, never()).recalculateAndDeductStorage(2L);
    }

    @Test
    @DisplayName("scheduler is active only in APP_MODE=scheduler")
    void schedulerActiveOnlyInSchedulerMode() {
        ConditionalOnProperty condition = StorageBillingScheduler.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(condition).isNotNull();
        assertThat(condition.name()).containsExactly("APP_MODE");
        assertThat(condition.havingValue()).isEqualTo("scheduler");
    }

    @Test
    @DisplayName("billing schedule runs after retention by default")
    void billingScheduleRunsAfterRetentionByDefault() throws NoSuchMethodException {
        Method method = StorageBillingScheduler.class.getMethod("recalculateSubscribedStorageUsage");
        Scheduled scheduled = method.getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("${wallet.storage.billing-cron:0 10 3 * * ?}");
        assertThat(scheduled.zone()).isEqualTo("${wallet.storage.billing-zone:Asia/Seoul}");
    }

    private Company company(Long companyId) {
        Company company = Company.builder()
                .name("Company " + companyId)
                .build();
        company.setId(companyId);
        return company;
    }
}
