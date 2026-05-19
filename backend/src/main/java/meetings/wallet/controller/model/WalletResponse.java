package meetings.wallet.controller.model;

import meetings.wallet.service.model.WalletDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for wallet balance information.
 * 
 * <p>
 * This DTO is used in the controller layer when returning wallet balance
 * information to clients.
 * Converted from Service DTO (WalletDto).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletResponse {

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
     * Creates a WalletResponse from a WalletDto.
     * 
     * @param walletDto WalletDto from service layer (must not be null)
     * @return Created WalletResponse
     */
    public static WalletResponse of(WalletDto walletDto) {
        if (walletDto == null) {
            return null;
        }

        return WalletResponse.builder()
                .id(walletDto.getId())
                .companyId(walletDto.getCompanyId())
                .creditBalance(walletDto.getCreditBalance())
                .storageBytes(walletDto.getStorageBytes())
                .storageExpiresAt(walletDto.getStorageExpiresAt())
                .createdAt(walletDto.getCreatedAt())
                .updatedAt(walletDto.getUpdatedAt())
                .build();
    }
}
