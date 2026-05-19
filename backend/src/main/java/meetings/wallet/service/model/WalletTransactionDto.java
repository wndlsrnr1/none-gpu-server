package meetings.wallet.service.model;

import meetings.global.enums.ResourceType;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service DTO containing wallet transaction information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring wallet transaction
 * information.
 * Converted from Entity and then converted again to Controller DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletTransactionDto {

    /** Transaction ID. */
    private Long id;

    /** User wallet ID. */
    private Long userWalletId;

    /** Type of transaction. */
    private WalletTransactionType transactionType;

    /** Type of resource affected. */
    private ResourceType resourceType;

    /** Amount of change (positive for increases, negative for decreases). */
    private BigDecimal amount;

    /** ID of the order that triggered this transaction (nullable). */
    private Long orderId;

    /** Human-readable description of the transaction. */
    private String description;

    /** Time when the transaction was created. */
    private LocalDateTime createdAt;

    /**
     * Creates a WalletTransactionDto from a WalletTransaction entity.
     * 
     * @param transaction WalletTransaction entity (must not be null)
     * @return Created WalletTransactionDto
     */
    public static WalletTransactionDto of(WalletTransaction transaction) {
        if (transaction == null) {
            return null;
        }

        return WalletTransactionDto.builder()
                .id(transaction.getId())
                .userWalletId(transaction.getUserWallet().getId())
                .transactionType(transaction.getTransactionType())
                .resourceType(transaction.getResourceType())
                .amount(transaction.getAmount())
                .orderId(transaction.getOrderId())
                .description(transaction.getDescription())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
