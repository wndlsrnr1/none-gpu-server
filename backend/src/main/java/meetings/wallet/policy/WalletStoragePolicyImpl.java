package meetings.wallet.policy;

import meetings.storage.service.FileLifecycleService;
import meetings.storage.util.FileTypeClassifier;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Implementation of {@link WalletStoragePolicy}.
 * 
 * <p>
 * This class provides the actual implementation of wallet storage subscription
 * checking and usage calculation logic.
 * 
 * <p>
 * Business rules:
 * <ul>
 * <li>Subscription active: storageExpiresAt != null AND storageBytes > 0</li>
 * <li>Storage is charged for audio and document files only</li>
 * <li>Total usage includes all files (audio and documents) owned by the company</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class WalletStoragePolicyImpl implements WalletStoragePolicy {

    private final WalletService walletService;
    private final FileLifecycleService fileLifecycleService;

    @Override
    public boolean isSubscribed(Long companyId) {
        WalletDto wallet = walletService.getWallet(companyId);
        
        // Subscription is active if storageExpiresAt is not null AND storageBytes > 0
        return wallet.getStorageExpiresAt() != null 
                && wallet.getStorageBytes() != null 
                && wallet.getStorageBytes() > 0;
    }

    @Override
    public Long calculateTotalStorageUsage(Long companyId) {
        return fileLifecycleService.getSessionArtifactStorageBytes(companyId);
    }

    @Override
    public boolean shouldChargeStorage(String fileExtension) {
        return FileTypeClassifier.shouldChargeStorage(fileExtension);
    }
}
