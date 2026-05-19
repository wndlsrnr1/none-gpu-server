package meetings.wallet.service;

import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ClientException;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.wallet.policy.WalletStoragePolicy;
import meetings.wallet.service.model.WalletDto;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service implementation class for wallet storage deduction and return
 * operations.
 * 
 * <p>
 * This class is an implementation of the {@link WalletStorageService}
 * interface,
 * implementing business logic for storage deduction based on file operations.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Storage deduction for saved files</li>
 * <li>Storage return for deleted files</li>
 * <li>Total storage usage recalculation</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 */
@Service
@Slf4j
@Transactional
public class WalletStorageServiceImpl implements WalletStorageService {

    private final WalletService walletService;
    private final WalletStoragePolicy walletStoragePolicy;
    private final FileLifecycleService fileLifecycleService;

    public WalletStorageServiceImpl(@Lazy WalletService walletService,
            WalletStoragePolicy walletStoragePolicy,
            FileLifecycleService fileLifecycleService) {
        this.walletService = walletService;
        this.walletStoragePolicy = walletStoragePolicy;
        this.fileLifecycleService = fileLifecycleService;
    }

    @Override
    @Transactional
    public void deductStorageForFile(Long companyId, Long fileId) {
        if (!isCompanySubscribed(companyId)) {
            log.debug("Company is not subscribed, skipping storage deduction. companyId={}, fileId={}",
                    companyId, fileId);
            return;
        }

        // Get file
        File file = fileLifecycleService.requireAvailableFile(fileId, "File");

        // Get file size
        Long fileSizeBytes = file.getSizeBytes();
        if (fileSizeBytes == null || fileSizeBytes <= 0) {
            log.debug("File size is not available for storage deduction. fileId={}", fileId);
            return; // No deduction if file size is not available
        }

        // Deduct storage
        try {
            walletService.useStorage(companyId, fileSizeBytes);
            log.info("Deducted {} bytes from wallet for file {}. companyId={}",
                    fileSizeBytes, fileId, companyId);
        } catch (ClientException e) {
            // Re-throw ClientException (e.g., insufficient balance)
            log.error("Failed to deduct wallet storage for file {}. companyId={}, error={}",
                    fileId, companyId, e.getMessage());
            throw e;
        } catch (Exception e) {
            // Log unexpected errors but don't fail file save
            log.error("Unexpected error while deducting wallet storage for file {}. companyId={}",
                    fileId, companyId, e);
            // Note: We don't throw here to avoid failing file save
            // This is a business decision: file save should succeed even if storage
            // deduction fails
        }
    }

    @Override
    @Transactional
    public void returnStorageForFile(Long companyId, Long fileId) {
        if (!isCompanySubscribed(companyId)) {
            log.debug("Company is not subscribed, skipping storage return. companyId={}, fileId={}",
                    companyId, fileId);
            return;
        }

        // Note: Since file is already deleted when this method is called,
        // we cannot retrieve its size from the database.
        // Storage will be automatically adjusted during the next recalculation
        // (daily at 3 AM or on subscription payment).
        log.debug("Storage return skipped for deleted file. companyId={}, fileId={}. " +
                "Storage will be adjusted during next recalculation.", companyId, fileId);
    }

    @Override
    @Transactional
    public void recalculateAndDeductStorage(Long companyId) {
        if (!isCompanySubscribed(companyId)) {
            log.debug("Company is not subscribed, skipping storage recalculation. companyId={}",
                    companyId);
            return;
        }

        try {
            Long totalUsage = walletStoragePolicy.calculateTotalStorageUsage(companyId);
            Long currentStorage = getCurrentStorage(companyId);
            Long deductionAmount = calculateStorageDeductionAmount(totalUsage, currentStorage);

            if (deductionAmount > 0) {
                deductStorageSafely(companyId, totalUsage, currentStorage, deductionAmount);
            } else {
                log.debug("No storage usage to deduct for company {}. totalUsage=0", companyId);
            }
        } catch (ClientException e) {
            log.error("Failed to recalculate storage for company {}. companyId={}, error={}",
                    companyId, companyId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error while recalculating storage for company {}. companyId={}",
                    companyId, companyId, e);
            // Note: We don't throw here to avoid failing scheduled tasks
        }
    }

    /**
     * Checks if a company has an active storage subscription.
     * 
     * @param companyId Company ID (must not be null)
     * @return true if the company is subscribed, false otherwise
     */
    private boolean isCompanySubscribed(Long companyId) {
        return walletStoragePolicy.isSubscribed(companyId);
    }

    /**
     * Gets the current storage capacity for a company.
     * 
     * @param companyId Company ID (must not be null)
     * @return Current storage capacity in bytes (0 if null)
     */
    private Long getCurrentStorage(Long companyId) {
        WalletDto wallet = walletService.getWallet(companyId);
        return wallet.getStorageBytes() != null ? wallet.getStorageBytes() : 0L;
    }

    /**
     * Calculates the amount of storage to deduct based on total usage and current
     * storage.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>If totalUsage > currentStorage: deduct all currentStorage (set to 0)</li>
     * <li>If totalUsage <= currentStorage: deduct totalUsage</li>
     * <li>If totalUsage is 0: no deduction needed</li>
     * </ul>
     * 
     * @param totalUsage     Total storage usage in bytes (must not be null)
     * @param currentStorage Current storage capacity in bytes (must not be null)
     * @return Amount to deduct in bytes (0 if no deduction needed)
     */
    private Long calculateStorageDeductionAmount(Long totalUsage, Long currentStorage) {
        if (totalUsage == null || totalUsage <= 0) {
            return 0L;
        }

        // If usage exceeds available storage, deduct all available storage
        if (totalUsage > currentStorage) {
            return currentStorage;
        }

        // Otherwise, deduct the total usage
        return totalUsage;
    }

    /**
     * Deducts storage safely, handling edge cases and logging appropriately.
     * 
     * <p>
     * This method performs the actual storage deduction and logs warnings
     * if usage exceeds available storage.
     * 
     * @param companyId       Company ID (must not be null)
     * @param totalUsage      Total storage usage in bytes (must not be null)
     * @param currentStorage  Current storage capacity in bytes (must not be null)
     * @param deductionAmount Amount to deduct in bytes (must not be null, must be
     *                        positive)
     */
    private void deductStorageSafely(Long companyId, Long totalUsage, Long currentStorage, Long deductionAmount) {
        if (totalUsage > currentStorage) {
            log.warn("Storage usage exceeds available storage. companyId={}, totalUsage={}, availableStorage={}",
                    companyId, totalUsage, currentStorage);
        }

        walletService.useStorage(companyId, deductionAmount);
        log.info("Recalculated and deducted storage for company {}. totalUsage={} bytes, deducted={} bytes",
                companyId, totalUsage, deductionAmount);
    }
}
