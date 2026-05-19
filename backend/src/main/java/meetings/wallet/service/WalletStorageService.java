package meetings.wallet.service;

/**
 * Service interface for wallet storage deduction and return operations.
 * 
 * <p>
 * This interface defines the contract for storage-related business logic such
 * as
 * deducting storage when files are saved and returning storage when files are
 * deleted.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Storage deduction for saved files (only for subscribed companies)</li>
 * <li>Storage return for deleted files (only for subscribed companies)</li>
 * <li>Total storage usage recalculation and deduction</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 * 
 * <p>
 * Business rules:
 * <ul>
 * <li>Storage is only deducted/returned for subscribed companies</li>
 * <li>Non-subscribed companies: No deduction (30-day free storage)</li>
 * <li>Total usage recalculation: Sum of all files owned by the company</li>
 * </ul>
 */
public interface WalletStorageService {

    /**
     * Deducts storage for a saved file.
     * 
     * <p>
     * This method deducts the file size from the company's wallet storage.
     * Only performs deduction if the company is subscribed.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Only deducts if company is subscribed</li>
     * <li>Deducts file size in bytes</li>
     * <li>No deduction for non-subscribed companies</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @param fileId    ID of the file that was saved (must not be null)
     */
    void deductStorageForFile(Long companyId, Long fileId);

    /**
     * Returns storage for a deleted file.
     * 
     * <p>
     * This method returns the file size to the company's wallet storage.
     * Only performs return if the company is subscribed.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Only returns if company is subscribed</li>
     * <li>Returns file size in bytes</li>
     * <li>No return for non-subscribed companies</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @param fileId    ID of the file that was deleted (must not be null)
     */
    void returnStorageForFile(Long companyId, Long fileId);

    /**
     * Recalculates total storage usage and deducts from wallet.
     * 
     * <p>
     * This method calculates the total storage usage for all files owned by the
     * company
     * and deducts the difference from the wallet storage.
     * This is used for subscription payment and daily scheduled tasks.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Only recalculates if company is subscribed</li>
     * <li>Calculates sum of all files (audio and documents)</li>
     * <li>Deducts the total usage from wallet storage</li>
     * <li>No recalculation for non-subscribed companies</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     */
    void recalculateAndDeductStorage(Long companyId);
}
