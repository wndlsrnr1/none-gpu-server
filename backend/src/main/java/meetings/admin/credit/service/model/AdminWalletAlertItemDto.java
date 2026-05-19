package meetings.admin.credit.service.model;

import java.time.LocalDateTime;

public record AdminWalletAlertItemDto(
        Long companyId,
        String companyName,
        Long creditBalance,
        Long storageBytes,
        LocalDateTime storageExpiresAt,
        String reason) {
}
