package meetings.wallet.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.policy.WalletStoragePolicy;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Validator component for wallet storage validation.
 * 
 * <p>
 * This class validates wallet storage capacity before file save operations.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>Storage capacity validation before file save (only for subscribed
 * companies)</li>
 * <li>Checks if current usage + new file size <= available storage</li>
 * </ul>
 * 
 * <p>
 * Business rules:
 * <ul>
 * <li>Subscribed companies: Validate storage capacity before save</li>
 * <li>Non-subscribed companies: No validation (30-day free storage)</li>
 * </ul>
 */
@Component
public class WalletStorageValidator {

    private final WalletService walletService;
    private final WalletStoragePolicy walletStoragePolicy;

    public WalletStorageValidator(@Lazy WalletService walletService,
            WalletStoragePolicy walletStoragePolicy) {
        this.walletService = walletService;
        this.walletStoragePolicy = walletStoragePolicy;
    }

    /**
     * Validates wallet storage capacity before saving a file.
     * 
     * <p>
     * This method checks if the company has sufficient storage capacity for the new
     * file.
     * Validation is only performed for subscribed companies.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>If company is subscribed: Validate that current usage + new file size <=
     * available storage</li>
     * <li>If company is not subscribed: No validation (pass through, 30-day free
     * storage)</li>
     * </ul>
     * 
     * @param companyId     Company ID (must not be null)
     * @param fileSizeBytes Size of the file to save in bytes (must not be null,
     *                      must be positive)
     * @throws ClientException if storage capacity is insufficient (only for
     *                         subscribed companies)
     */
    public void validateStorageBeforeSave(Long companyId, Long fileSizeBytes) {
        if (fileSizeBytes == null || fileSizeBytes <= 0) {
            return; // No validation needed for invalid file size
        }

        // Check if company is subscribed
        boolean isSubscribed = walletStoragePolicy.isSubscribed(companyId);
        if (!isSubscribed) {
            return; // No validation for non-subscribed companies (30-day free storage)
        }

        // Get current wallet balance
        WalletDto wallet = walletService.getWallet(companyId);
        Long availableStorage = wallet.getStorageBytes() != null ? wallet.getStorageBytes() : 0L;

        // Calculate current usage
        Long currentUsage = walletStoragePolicy.calculateTotalStorageUsage(companyId);

        // Calculate required storage after save
        Long requiredStorage = currentUsage + fileSizeBytes;

        // Validate storage capacity
        if (requiredStorage > availableStorage) {
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient storage capacity. required=%d bytes, available=%d bytes, currentUsage=%d bytes"
                            .formatted(requiredStorage, availableStorage, currentUsage));
        }
    }
}
