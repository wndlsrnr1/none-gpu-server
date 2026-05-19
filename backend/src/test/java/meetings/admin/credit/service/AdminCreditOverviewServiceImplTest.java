package meetings.admin.credit.service;

import meetings.accounts.entity.Company;
import meetings.admin.credit.service.model.AdminCreditOverviewDto;
import meetings.admin.credit.service.model.AdminWalletAlertItemDto;
import meetings.global.enums.ResourceType;
import meetings.wallet.entity.UserWallet;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;
import meetings.wallet.repository.UserWalletRepository;
import meetings.wallet.repository.WalletTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCreditOverviewServiceImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-12T03:15:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Mock
    private UserWalletRepository userWalletRepository;

    @Mock
    private WalletTransactionRepository walletTransactionRepository;

    @Test
    void getOverviewReturnsCreditTrendAndWalletAlerts() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        LocalDateTime todayStart = LocalDateTime.of(2026, 5, 12, 0, 0);
        LocalDateTime storageExpiringEnd = LocalDateTime.of(2026, 5, 19, 23, 59, 59);
        UserWallet lowCreditWallet = wallet(100L, "저크레딧 회사", 8L, 0L, null);
        UserWallet expiringWallet = wallet(101L, "스토리지 회사", 50L, 1024L, LocalDateTime.of(2026, 5, 18, 0, 0));

        when(userWalletRepository.countByCreditBalanceLessThanEqual(10L)).thenReturn(5L);
        when(userWalletRepository.countByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqual(
                0L, todayStart, storageExpiringEnd)).thenReturn(2L);
        WalletTransaction purchase = transaction(WalletTransactionType.PURCHASE, "100", todayStart.plusHours(1));
        WalletTransaction usage = transaction(WalletTransactionType.USAGE_CREDIT, "-30", todayStart.plusHours(2));
        WalletTransaction adminDebit = transaction(WalletTransactionType.ADMIN_DEBIT, "-10", todayStart.plusHours(3));
        when(walletTransactionRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(purchase, usage, adminDebit));
        when(userWalletRepository.findTop5ByCreditBalanceLessThanEqualOrderByUpdatedAtAsc(10L))
                .thenReturn(List.of(lowCreditWallet));
        when(userWalletRepository.findTop5ByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqualOrderByStorageExpiresAtAsc(
                0L, todayStart, storageExpiringEnd)).thenReturn(List.of(expiringWallet));

        AdminCreditOverviewService service = new AdminCreditOverviewServiceImpl(
                userWalletRepository,
                walletTransactionRepository,
                FIXED_CLOCK);
        AdminCreditOverviewDto overview = service.getOverview();

        assertThat(overview.lowCreditWalletCount()).isEqualTo(5L);
        assertThat(overview.storageExpiringWalletCount()).isEqualTo(2L);
        assertThat(overview.trends()).hasSize(30);
        assertThat(overview.trends().get(0).date()).isEqualTo(LocalDate.of(2026, 4, 13));
        assertThat(overview.trends().get(29).purchasedCredit()).isEqualByComparingTo("100");
        assertThat(overview.trends().get(29).usedCredit()).isEqualByComparingTo("30");
        assertThat(overview.trends().get(29).adminAdjustedCredit()).isEqualByComparingTo("10");
        assertThat(overview.walletAlerts()).extracting(AdminWalletAlertItemDto::reason)
                .containsExactly("LOW_CREDIT", "STORAGE_EXPIRING");
    }

    private WalletTransaction transaction(
            WalletTransactionType transactionType,
            String amount,
            LocalDateTime createdAt) {
        WalletTransaction transaction = mock(WalletTransaction.class);
        when(transaction.getTransactionType()).thenReturn(transactionType);
        when(transaction.getResourceType()).thenReturn(ResourceType.CREDIT);
        when(transaction.getAmount()).thenReturn(new BigDecimal(amount));
        when(transaction.getCreatedAt()).thenReturn(createdAt);
        return transaction;
    }

    private UserWallet wallet(
            Long companyId,
            String companyName,
            Long creditBalance,
            Long storageBytes,
            LocalDateTime storageExpiresAt) {
        UserWallet wallet = mock(UserWallet.class);
        Company company = mock(Company.class);
        when(company.getId()).thenReturn(companyId);
        when(company.getName()).thenReturn(companyName);
        when(wallet.getCompany()).thenReturn(company);
        when(wallet.getCreditBalance()).thenReturn(creditBalance);
        when(wallet.getStorageBytes()).thenReturn(storageBytes);
        when(wallet.getStorageExpiresAt()).thenReturn(storageExpiresAt);
        return wallet;
    }
}
