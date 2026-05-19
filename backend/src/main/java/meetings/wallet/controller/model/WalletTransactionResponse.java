package meetings.wallet.controller.model;

import meetings.global.enums.ResourceType;
import meetings.wallet.enums.WalletTransactionType;
import meetings.wallet.service.model.WalletTransactionDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for wallet transaction information.
 * 
 * <p>
 * This DTO is used in the controller layer when returning wallet transaction
 * information to clients.
 * Converted from Service DTO (WalletTransactionDto).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletTransactionResponse {

    /** Transaction ID. */
    private Long id;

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
     * Creates a WalletTransactionResponse from a WalletTransactionDto.
     * 
     * @param transactionDto WalletTransactionDto from service layer (must not be null)
     * @return Created WalletTransactionResponse
     */
    public static WalletTransactionResponse of(WalletTransactionDto transactionDto) {
        if (transactionDto == null) {
            return null;
        }

        return WalletTransactionResponse.builder()
                .id(transactionDto.getId())
                .transactionType(transactionDto.getTransactionType())
                .resourceType(transactionDto.getResourceType())
                .amount(transactionDto.getAmount())
                .orderId(transactionDto.getOrderId())
                .description(transactionDto.getDescription())
                .createdAt(transactionDto.getCreatedAt())
                .build();
    }
}
