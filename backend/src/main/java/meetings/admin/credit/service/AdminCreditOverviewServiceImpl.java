package meetings.admin.credit.service;

import meetings.admin.credit.service.model.AdminCreditOverviewDto;
import meetings.admin.credit.service.model.AdminCreditTrendPointDto;
import meetings.admin.credit.service.model.AdminWalletAlertItemDto;
import meetings.global.enums.ResourceType;
import meetings.wallet.entity.UserWallet;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;
import meetings.wallet.repository.UserWalletRepository;
import meetings.wallet.repository.WalletTransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class AdminCreditOverviewServiceImpl implements AdminCreditOverviewService {

    private static final int TREND_DAYS = 30;
    private static final long LOW_CREDIT_THRESHOLD = 10L;
    private static final long POSITIVE_STORAGE_THRESHOLD = 0L;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final String LOW_CREDIT_REASON = "LOW_CREDIT";
    private static final String STORAGE_EXPIRING_REASON = "STORAGE_EXPIRING";

    private final UserWalletRepository userWalletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final Clock clock;

    @Autowired
    public AdminCreditOverviewServiceImpl(
            UserWalletRepository userWalletRepository,
            WalletTransactionRepository walletTransactionRepository) {
        this(userWalletRepository, walletTransactionRepository, Clock.systemDefaultZone());
    }

    AdminCreditOverviewServiceImpl(
            UserWalletRepository userWalletRepository,
            WalletTransactionRepository walletTransactionRepository,
            Clock clock) {
        this.userWalletRepository = userWalletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.clock = clock;
    }

    @Override
    public AdminCreditOverviewDto getOverview() {
        LocalDate today = LocalDate.now(clock);
        List<LocalDate> dates = createTrendDates(today);
        LocalDateTime trendStart = dates.get(0).atStartOfDay();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        LocalDateTime storageExpiringEnd = today.plusDays(7).atTime(23, 59, 59);
        List<WalletTransaction> creditTransactions = walletTransactionRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, tomorrowStart);

        return new AdminCreditOverviewDto(
                LocalDateTime.now(clock),
                userWalletRepository.countByCreditBalanceLessThanEqual(LOW_CREDIT_THRESHOLD),
                userWalletRepository.countByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqual(
                        POSITIVE_STORAGE_THRESHOLD,
                        todayStart,
                        storageExpiringEnd),
                buildTrends(dates, creditTransactions),
                buildWalletAlerts(todayStart, storageExpiringEnd));
    }

    private List<AdminCreditTrendPointDto> buildTrends(
            List<LocalDate> dates,
            List<WalletTransaction> transactions) {
        Map<LocalDate, List<WalletTransaction>> transactionsByDate = groupByDate(
                transactions.stream()
                        .filter(transaction -> ResourceType.CREDIT == transaction.getResourceType())
                        .toList(),
                transaction -> transaction.getCreatedAt().toLocalDate());

        return dates.stream()
                .map(date -> toTrendPoint(date, transactionsByDate.getOrDefault(date, List.of())))
                .toList();
    }

    private AdminCreditTrendPointDto toTrendPoint(LocalDate date, List<WalletTransaction> transactions) {
        return new AdminCreditTrendPointDto(
                date,
                sumTransactions(transactions, WalletTransactionType.PURCHASE),
                sumTransactions(transactions, WalletTransactionType.USAGE_CREDIT),
                sumAdminAdjustedTransactions(transactions));
    }

    private List<AdminWalletAlertItemDto> buildWalletAlerts(
            LocalDateTime todayStart,
            LocalDateTime storageExpiringEnd) {
        Map<Long, AdminWalletAlertItemDto> alertsByCompany = new LinkedHashMap<>();
        userWalletRepository.findTop5ByCreditBalanceLessThanEqualOrderByUpdatedAtAsc(LOW_CREDIT_THRESHOLD)
                .forEach(wallet -> putWalletAlert(alertsByCompany, wallet, LOW_CREDIT_REASON));
        userWalletRepository
                .findTop5ByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqualOrderByStorageExpiresAtAsc(
                        POSITIVE_STORAGE_THRESHOLD,
                        todayStart,
                        storageExpiringEnd)
                .forEach(wallet -> putWalletAlert(alertsByCompany, wallet, STORAGE_EXPIRING_REASON));

        return new ArrayList<>(alertsByCompany.values()).stream()
                .limit(5)
                .toList();
    }

    private void putWalletAlert(
            Map<Long, AdminWalletAlertItemDto> alertsByCompany,
            UserWallet wallet,
            String reason) {
        Long companyId = wallet.getCompany().getId();
        alertsByCompany.putIfAbsent(
                companyId,
                new AdminWalletAlertItemDto(
                        companyId,
                        wallet.getCompany().getName(),
                        wallet.getCreditBalance(),
                        wallet.getStorageBytes(),
                        wallet.getStorageExpiresAt(),
                        reason));
    }

    private BigDecimal sumTransactions(List<WalletTransaction> transactions, WalletTransactionType transactionType) {
        return transactions.stream()
                .filter(transaction -> transactionType == transaction.getTransactionType())
                .map(transaction -> transaction.getAmount().abs())
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal sumAdminAdjustedTransactions(List<WalletTransaction> transactions) {
        return transactions.stream()
                .filter(transaction -> WalletTransactionType.ADMIN_CREDIT == transaction.getTransactionType()
                        || WalletTransactionType.ADMIN_DEBIT == transaction.getTransactionType())
                .map(transaction -> transaction.getAmount().abs())
                .reduce(ZERO, BigDecimal::add);
    }

    private List<LocalDate> createTrendDates(LocalDate today) {
        return IntStream.range(0, TREND_DAYS)
                .mapToObj(index -> today.minusDays(TREND_DAYS - 1L - index))
                .toList();
    }

    private <T> Map<LocalDate, List<T>> groupByDate(List<T> values, Function<T, LocalDate> dateExtractor) {
        return values.stream()
                .collect(Collectors.groupingBy(dateExtractor));
    }
}
