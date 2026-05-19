package meetings.wallet.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Enum representing the type of wallet transaction.
 * 
 * <p>
 * This enum defines the different types of transactions that can occur in a user's wallet.
 * Each transaction type represents a different reason for a balance change.
 */
@Getter
@RequiredArgsConstructor
public enum WalletTransactionType {

    /**
     * Purchase transaction.
     * 
     * <p>
     * Resources granted to the user when they purchase a product.
     * This is triggered by OrderFulfilledEvent.
     */
    PURCHASE("purchase"),

    /**
     * Credit usage transaction.
     * 
     * <p>
     * Credit deducted when the user uses AI features (e.g., meeting minutes generation).
     */
    USAGE_CREDIT("usage_credit"),

    /**
     * Storage usage transaction.
     * 
     * <p>
     * Storage capacity deducted when the user uploads files.
     */
    USAGE_STORAGE("usage_storage"),

    /**
     * Admin credit adjustment (increase).
     * 
     * <p>
     * Credit manually added by an administrator.
     */
    ADMIN_CREDIT("admin_credit"),

    /**
     * Admin debit adjustment (decrease).
     * 
     * <p>
     * Credit or storage manually deducted by an administrator.
     */
    ADMIN_DEBIT("admin_debit"),

    /**
     * Storage expiration transaction.
     * 
     * <p>
     * Storage capacity expired due to time limit (e.g., monthly subscription expired).
     * This is typically processed by a scheduled task.
     */
    EXPIRATION("expiration");

    /** String value of the transaction type. */
    private final String value;
}
