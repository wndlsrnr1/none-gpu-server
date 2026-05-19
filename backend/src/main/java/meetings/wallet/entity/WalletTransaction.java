package meetings.wallet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.global.enums.ResourceType;
import meetings.wallet.enums.WalletTransactionType;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * WalletTransaction entity representing a transaction log for wallet balance changes.
 * 
 * <p>
 * This entity stores a complete audit trail of all wallet balance changes.
 * Every credit or storage change is recorded as a transaction.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>userWallet: Wallet that this transaction belongs to (required)</li>
 * <li>transactionType: Type of transaction (PURCHASE, USAGE, ADMIN, etc.)</li>
 * <li>resourceType: Type of resource affected (CREDIT or STORAGE_BYTE)</li>
 * <li>amount: Amount of change (positive for increases, negative for decreases)</li>
 * <li>orderId: ID of the order that triggered this transaction (nullable)</li>
 * <li>description: Human-readable description of the transaction</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with UserWallet (required, owner of the transaction)</li>
 * </ul>
 * 
 * <p>
 * Note: The amount field uses BigDecimal for precision. For CREDIT, it represents
 * the number of credits. For STORAGE_BYTE, it represents bytes.
 */
@Entity
@Table(name = "wallet_transactions", indexes = {
        @Index(name = "idx_wallet_transaction_wallet", columnList = "user_wallet_id"),
        @Index(name = "idx_wallet_transaction_type", columnList = "transaction_type"),
        @Index(name = "idx_wallet_transaction_created", columnList = "created_at"),
        @Index(name = "idx_wallet_transaction_order", columnList = "order_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Wallet that this transaction belongs to.
     * 
     * <p>
     * This field is required and cannot be null.
     * All transactions must be associated with a wallet.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_wallet_id", nullable = false)
    private UserWallet userWallet;

    /**
     * Type of transaction.
     * 
     * <p>
     * This indicates the reason for the transaction (e.g., PURCHASE, USAGE, ADMIN).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 50)
    private WalletTransactionType transactionType;

    /**
     * Type of resource affected by this transaction.
     * 
     * <p>
     * This indicates whether the transaction affects CREDIT or STORAGE_BYTE.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 50)
    private ResourceType resourceType;

    /**
     * Amount of change.
     * 
     * <p>
     * This represents the amount of change in the wallet balance.
     * Positive values indicate increases, negative values indicate decreases.
     * For CREDIT, this represents the number of credits.
     * For STORAGE_BYTE, this represents bytes.
     */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /**
     * ID of the order that triggered this transaction.
     * 
     * <p>
     * This field is nullable and is set when the transaction is related to an order
     * (e.g., PURCHASE transactions).
     */
    @Column(name = "order_id")
    private Long orderId;

    /**
     * Human-readable description of the transaction.
     * 
     * <p>
     * This field provides additional context about the transaction
     * (e.g., "Purchased 1000 credits", "Used 500MB for file upload").
     */
    @Column(length = 500)
    private String description;

    /**
     * Time when the transaction was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public WalletTransaction(UserWallet userWallet, WalletTransactionType transactionType,
            ResourceType resourceType, BigDecimal amount, Long orderId, String description) {
        this.userWallet = userWallet;
        this.transactionType = transactionType;
        this.resourceType = resourceType;
        this.amount = amount;
        this.orderId = orderId;
        this.description = description;
    }
}
