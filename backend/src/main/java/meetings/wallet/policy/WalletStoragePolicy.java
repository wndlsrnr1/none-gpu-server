package meetings.wallet.policy;

/**
 * Policy interface for wallet storage subscription and usage calculations.
 * 
 * <p>
 * This interface defines the contract for:
 * <ul>
 * <li>Checking if a company has an active storage subscription</li>
 * <li>Calculating total storage usage for a company</li>
 * <li>Determining if a file type should be charged for storage</li>
 * </ul>
 * 
 * <p>
 * Business rules:
 * <ul>
 * <li>Subscription active: storageExpiresAt != null AND storageBytes > 0</li>
 * <li>Storage is charged for audio and document files only</li>
 * <li>Total usage includes all files (audio and documents) owned by the company</li>
 * </ul>
 * 
 * <p>
 * Following Effective Java Item 20 principle, this interface separates
 * contract from implementation.
 */
public interface WalletStoragePolicy {

    /**
     * Checks if a company has an active storage subscription.
     * 
     * <p>
     * A company is considered subscribed if:
     * <ul>
     * <li>storageExpiresAt is not null (has expiration date)</li>
     * <li>storageBytes is greater than 0 (has storage capacity)</li>
     * </ul>
     * 
     * @param companyId ID of the company (must not be null)
     * @return true if the company has an active subscription, false otherwise
     */
    boolean isSubscribed(Long companyId);

    /**
     * Calculates total storage usage for a company.
     * 
     * <p>
     * This method calculates the sum of sizeBytes for all files owned by the company.
     * Files are associated with companies through SessionRecording → Session → Company path.
     * 
     * <p>
     * Only files with status AVAILABLE are included in the calculation.
     * 
     * @param companyId ID of the company (must not be null)
     * @return Total storage usage in bytes (0 if no files found)
     */
    Long calculateTotalStorageUsage(Long companyId);

    /**
     * Determines if a file type should be charged for storage.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Audio files: wav, mp3, m4a, aac, flac, ogg, wma, opus, webm</li>
     * <li>Document files: pdf, doc, docx, txt</li>
     * <li>Other file types: not charged</li>
     * </ul>
     * 
     * @param fileExtension File extension without dot (e.g., "wav", "pdf") (may be null)
     * @return true if the file type should be charged for storage, false otherwise
     */
    boolean shouldChargeStorage(String fileExtension);
}
