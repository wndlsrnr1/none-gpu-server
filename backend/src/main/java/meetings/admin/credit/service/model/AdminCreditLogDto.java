package meetings.admin.credit.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.ResourceType;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service DTO containing administrator credit log information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCreditLogDto {

    private Long id;

    private WalletTransactionType transactionType;

    private ResourceType resourceType;

    private BigDecimal amount;

    private Long orderId;

    private String description;

    private LocalDateTime createdAt;

    /**
     * Creates a DTO from a wallet transaction entity.
     *
     * @param transaction Wallet transaction entity
     * @return Administrator credit log DTO
     */
    public static AdminCreditLogDto of(WalletTransaction transaction) {
        return AdminCreditLogDto.builder()
                .id(transaction.getId())
                .transactionType(transaction.getTransactionType())
                .resourceType(transaction.getResourceType())
                .amount(transaction.getAmount())
                .orderId(transaction.getOrderId())
                .description(transaction.getDescription())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
