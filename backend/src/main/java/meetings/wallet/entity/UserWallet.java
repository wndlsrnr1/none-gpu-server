package meetings.wallet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.Company;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * UserWallet entity representing a company's wallet balance.
 * 
 * <p>
 * This entity stores the current balance of credits and storage capacity
 * for a company. Each company has exactly one wallet (OneToOne relationship).
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>company: Company that owns this wallet (required, OneToOne)</li>
 * <li>creditBalance: Current credit balance (default: 0)</li>
 * <li>storageBytes: Current storage capacity in bytes (default: 0)</li>
 * <li>storageExpiresAt: Expiration date for storage capacity (nullable, for
 * time-limited storage)</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>One-to-one with Company (required, owner of the wallet)</li>
 * </ul>
 * 
 * <p>
 * Note: Storage capacity can be time-limited (e.g., 1TB/month subscription).
 * When storageExpiresAt is set, the storage capacity expires at that time.
 */
@Entity
@Table(name = "user_wallets", indexes = {
        @Index(name = "idx_user_wallet_company", columnList = "company_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class UserWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Company that owns this wallet.
     * 
     * <p>
     * This field is required and cannot be null.
     * Each company has exactly one wallet.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false, unique = true)
    private Company company;

    /**
     * Current credit balance.
     * 
     * <p>
     * This represents the number of credits the company currently has.
     * Credits are used for AI features (e.g., meeting minutes generation).
     * Default value is 0.
     */
    @Column(name = "credit_balance", nullable = false)
    private Long creditBalance;

    /**
     * Current storage capacity in bytes.
     * 
     * <p>
     * This represents the total storage capacity the company currently has.
     * Storage capacity can be time-limited (see storageExpiresAt).
     * Default value is 0.
     */
    @Column(name = "storage_bytes", nullable = false)
    private Long storageBytes;

    /**
     * Expiration date for storage capacity.
     * 
     * <p>
     * This field is nullable and is used for time-limited storage subscriptions
     * (e.g., 1TB/month). When set, the storage capacity expires at this time.
     * If null, the storage capacity does not expire.
     */
    @Column(name = "storage_expires_at")
    private LocalDateTime storageExpiresAt;

    /**
     * Time when the wallet was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the wallet was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public UserWallet(Company company, Long creditBalance, Long storageBytes, LocalDateTime storageExpiresAt) {
        this.company = company;
        this.creditBalance = creditBalance != null ? creditBalance : 0L;
        this.storageBytes = storageBytes != null ? storageBytes : 0L;
        this.storageExpiresAt = storageExpiresAt;
    }

    /**
     * Sets the credit balance.
     * 
     * <p>
     * This method is used by the service layer to update the credit balance.
     * 
     * @param creditBalance Credit balance to set (must not be null)
     */
    public void setCreditBalance(Long creditBalance) {
        this.creditBalance = creditBalance;
    }

    /**
     * Sets the storage capacity in bytes.
     * 
     * <p>
     * This method is used by the service layer to update the storage capacity.
     * 
     * @param storageBytes Storage capacity in bytes to set (must not be null)
     */
    public void setStorageBytes(Long storageBytes) {
        this.storageBytes = storageBytes;
    }

    /**
     * Sets the storage expiration date.
     * 
     * <p>
     * This method is used by the service layer to update the storage expiration
     * date.
     * 
     * @param storageExpiresAt Expiration date to set (can be null)
     */
    public void setStorageExpiresAt(LocalDateTime storageExpiresAt) {
        this.storageExpiresAt = storageExpiresAt;
    }
}
