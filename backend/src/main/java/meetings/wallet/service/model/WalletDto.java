package meetings.wallet.service.model;

import meetings.wallet.entity.UserWallet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Service DTO containing wallet information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring wallet information.
 * Converted from Entity and then converted again to Controller DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletDto {

    /** Wallet ID. */
    private Long id;

    /** Company ID who owns this wallet. */
    private Long companyId;

    /** Current credit balance. */
    private Long creditBalance;

    /** Current storage capacity in bytes. */
    private Long storageBytes;

    /** Expiration date for storage capacity (nullable). */
    private LocalDateTime storageExpiresAt;

    /** Time when the wallet was created. */
    private LocalDateTime createdAt;

    /** Time when the wallet was last updated. */
    private LocalDateTime updatedAt;

    /**
     * Creates a WalletDto from a UserWallet entity.
     * 
     * @param wallet UserWallet entity (must not be null)
     * @return Created WalletDto
     */
    public static WalletDto of(UserWallet wallet) {
        if (wallet == null) {
            return null;
        }

        return WalletDto.builder()
                .id(wallet.getId())
                .companyId(wallet.getCompany().getId())
                .creditBalance(wallet.getCreditBalance())
                .storageBytes(wallet.getStorageBytes())
                .storageExpiresAt(wallet.getStorageExpiresAt())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }
}
