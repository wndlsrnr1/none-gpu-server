package meetings.admin.credit.service.model;

import java.time.LocalDateTime;
import java.util.List;

public record AdminCreditOverviewDto(
        LocalDateTime generatedAt,
        long lowCreditWalletCount,
        long storageExpiringWalletCount,
        List<AdminCreditTrendPointDto> trends,
        List<AdminWalletAlertItemDto> walletAlerts) {
}
