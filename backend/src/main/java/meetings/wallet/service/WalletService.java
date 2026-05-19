package meetings.wallet.service;

import meetings.wallet.service.model.WalletDto;
import meetings.wallet.service.model.WalletTransactionDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service interface for handling wallet-related business logic.
 * 
 * <p>
 * This interface defines the contract for wallet business logic such as
 * adding credits/storage, using resources, and retrieving wallet information.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Wallet balance management (credit and storage)</li>
 * <li>Resource usage tracking</li>
 * <li>Transaction log management</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 * 
 * <p>
 * This interface is used by the controller layer and event listeners.
 * Implementation classes access the database through repositories.
 */
public interface WalletService {

    /**
     * Adds credit to a company's wallet.
     * 
     * <p>
     * This method adds the specified amount of credit to the company's wallet.
     * If the company does not have a wallet, one is automatically created.
     * A transaction log entry is created for audit purposes.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Amount must be positive</li>
     * <li>Wallet is automatically created if it doesn't exist</li>
     * <li>Transaction log is always created</li>
     * </ul>
     * 
     * @param companyId   ID of the company (must not be null)
     * @param amount      Amount of credit to add (must be positive)
     * @param orderId     ID of the order that triggered this addition (nullable)
     * @param description Description of the transaction (nullable)
     */
    void addCredit(Long companyId, BigDecimal amount, Long orderId, String description);

    /**
     * Adds storage capacity to a company's wallet.
     * 
     * <p>
     * This method adds the specified amount of storage capacity to the company's
     * wallet.
     * If the company does not have a wallet, one is automatically created.
     * A transaction log entry is created for audit purposes.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Amount must be positive</li>
     * <li>Wallet is automatically created if it doesn't exist</li>
     * <li>Transaction log is always created</li>
     * <li>If expiresAt is provided, it updates the storage expiration date</li>
     * </ul>
     * 
     * @param companyId   ID of the company (must not be null)
     * @param amountBytes Amount of storage in bytes to add (must be positive)
     * @param expiresAt   Expiration date for the storage (nullable, for
     *                    time-limited storage)
     * @param orderId     ID of the order that triggered this addition (nullable)
     * @param description Description of the transaction (nullable)
     */
    void addStorage(Long companyId, BigDecimal amountBytes, LocalDateTime expiresAt, Long orderId, String description);

    /**
     * Uses credit from a company's wallet.
     * 
     * <p>
     * This method deducts the specified amount of credit from the company's wallet.
     * If the company has insufficient credit, an exception is thrown.
     * A transaction log entry is created for audit purposes.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Amount must be positive</li>
     * <li>Company must have sufficient credit balance</li>
     * <li>Transaction log is always created</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @param amount    Amount of credit to use (must be positive)
     * @throws meetings.common.exception.ClientException if company has insufficient
     *                                                   credit
     */
    void useCredit(Long companyId, BigDecimal amount);

    /**
     * Uses storage capacity from a company's wallet.
     * 
     * <p>
     * This method deducts the specified amount of storage capacity from the
     * company's
     * wallet.
     * If the company has insufficient storage, an exception is thrown.
     * A transaction log entry is created for audit purposes.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Amount must be positive</li>
     * <li>Company must have sufficient storage capacity</li>
     * <li>Transaction log is always created</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @param bytes     Amount of storage in bytes to use (must be positive)
     * @throws meetings.common.exception.ClientException if company has insufficient
     *                                                   storage
     */
    void useStorage(Long companyId, Long bytes);

    /**
     * Retrieves wallet information for a company.
     * 
     * <p>
     * This method retrieves the current wallet balance for a company.
     * If the company does not have a wallet, one is automatically created with zero
     * balance.
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @return WalletDto containing current wallet balance
     */
    WalletDto getWallet(Long companyId);

    /**
     * Retrieves transaction history for a company's wallet.
     * 
     * <p>
     * This method retrieves a paginated list of all transactions for a company's
     * wallet.
     * Transactions are ordered by creation date in descending order (newest first).
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @param pageable  Pagination and sorting information (must not be null)
     * @return Page of WalletTransactionDto objects
     */
    Page<WalletTransactionDto> getTransactionHistory(Long companyId, Pageable pageable);

    /**
     * Returns the total used credit minutes for a company (USAGE_CREDIT, CREDIT).
     * 1 credit = 1 minute.
     *
     * @param companyId Company ID (must not be null)
     * @return Total used minutes (0 if none)
     */
    long getTotalUsedCreditMinutes(Long companyId);
}
