package meetings.wallet.policy;

import meetings.storage.service.FileLifecycleService;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link WalletStoragePolicyImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet storage policy
 * implementation class.
 * It tests the {@link WalletStoragePolicyImpl} class which implements the
 * {@link WalletStoragePolicy} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without real dependencies</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates all business rules for storage subscription and usage calculation</li>
 * </ul>
 */
@DisplayName("Wallet Storage Policy Implementation Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletStoragePolicyImpl.class })
class WalletStoragePolicyImplTest {

    @MockBean
    private WalletService walletService;

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @Autowired
    private WalletStoragePolicy walletStoragePolicy;

    private Long companyId;
    private WalletDto subscribedWallet;
    private WalletDto nonSubscribedWallet;

    @BeforeEach
    void setUp() {
        companyId = 100L;

        subscribedWallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(1073741824L) // 1GB
                .storageExpiresAt(LocalDateTime.now().plusDays(30))
                .build();

        nonSubscribedWallet = WalletDto.builder()
                .id(2L)
                .companyId(companyId)
                .storageBytes(null)
                .storageExpiresAt(null)
                .build();
    }

    @Test
    @DisplayName("isSubscribed: Should return true for subscribed company")
    void testIsSubscribed_Subscribed() {
        // Given: Company with storageExpiresAt != null AND storageBytes > 0
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);

        // When: Check subscription
        boolean result = walletStoragePolicy.isSubscribed(companyId);

        // Then: Should return true
        assertThat(result).isTrue();
        verify(walletService, times(1)).getWallet(companyId);
    }

    @Test
    @DisplayName("isSubscribed: Should return false when storageExpiresAt is null")
    void testIsSubscribed_StorageExpiresAtNull() {
        // Given: Company with storageExpiresAt == null
        WalletDto wallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(1073741824L)
                .storageExpiresAt(null)
                .build();
        when(walletService.getWallet(companyId)).thenReturn(wallet);

        // When: Check subscription
        boolean result = walletStoragePolicy.isSubscribed(companyId);

        // Then: Should return false
        assertThat(result).isFalse();
        verify(walletService, times(1)).getWallet(companyId);
    }

    @Test
    @DisplayName("isSubscribed: Should return false when storageBytes is null")
    void testIsSubscribed_StorageBytesNull() {
        // Given: Company with storageBytes == null
        WalletDto wallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(null)
                .storageExpiresAt(LocalDateTime.now().plusDays(30))
                .build();
        when(walletService.getWallet(companyId)).thenReturn(wallet);

        // When: Check subscription
        boolean result = walletStoragePolicy.isSubscribed(companyId);

        // Then: Should return false
        assertThat(result).isFalse();
        verify(walletService, times(1)).getWallet(companyId);
    }

    @Test
    @DisplayName("isSubscribed: Should return false when storageBytes is zero")
    void testIsSubscribed_StorageBytesZero() {
        // Given: Company with storageBytes == 0
        WalletDto wallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(0L)
                .storageExpiresAt(LocalDateTime.now().plusDays(30))
                .build();
        when(walletService.getWallet(companyId)).thenReturn(wallet);

        // When: Check subscription
        boolean result = walletStoragePolicy.isSubscribed(companyId);

        // Then: Should return false
        assertThat(result).isFalse();
        verify(walletService, times(1)).getWallet(companyId);
    }

    @Test
    @DisplayName("isSubscribed: Should return false when storageExpiresAt is not null but storageBytes is zero")
    void testIsSubscribed_StorageExpiresAtNotNullButStorageBytesZero() {
        // Given: Company with storageExpiresAt != null AND storageBytes == 0
        WalletDto wallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(0L)
                .storageExpiresAt(LocalDateTime.now().plusDays(30))
                .build();
        when(walletService.getWallet(companyId)).thenReturn(wallet);

        // When: Check subscription
        boolean result = walletStoragePolicy.isSubscribed(companyId);

        // Then: Should return false
        assertThat(result).isFalse();
        verify(walletService, times(1)).getWallet(companyId);
    }

    @Test
    @DisplayName("calculateTotalStorageUsage: Should return sum when files exist")
    void testCalculateTotalStorageUsage_FilesExist() {
        // Given: Company with files
        Long totalUsage = 1024000L; // 1MB
        when(fileLifecycleService.getSessionArtifactStorageBytes(companyId)).thenReturn(totalUsage);

        // When: Calculate total storage usage
        Long result = walletStoragePolicy.calculateTotalStorageUsage(companyId);

        // Then: Should return sum
        assertThat(result).isEqualTo(totalUsage);
        verify(fileLifecycleService, times(1)).getSessionArtifactStorageBytes(companyId);
    }

    @Test
    @DisplayName("calculateTotalStorageUsage: Should return 0 when no files exist")
    void testCalculateTotalStorageUsage_NoFiles() {
        // Given: Company with no files
        when(fileLifecycleService.getSessionArtifactStorageBytes(companyId)).thenReturn(0L);

        // When: Calculate total storage usage
        Long result = walletStoragePolicy.calculateTotalStorageUsage(companyId);

        // Then: Should return 0
        assertThat(result).isEqualTo(0L);
        verify(fileLifecycleService, times(1)).getSessionArtifactStorageBytes(companyId);
    }

    @Test
    @DisplayName("calculateTotalStorageUsage: Should return sum for multiple files")
    void testCalculateTotalStorageUsage_MultipleFiles() {
        // Given: Company with multiple files (sum = 5MB)
        Long totalUsage = 5242880L; // 5MB
        when(fileLifecycleService.getSessionArtifactStorageBytes(companyId)).thenReturn(totalUsage);

        // When: Calculate total storage usage
        Long result = walletStoragePolicy.calculateTotalStorageUsage(companyId);

        // Then: Should return sum
        assertThat(result).isEqualTo(totalUsage);
        verify(fileLifecycleService, times(1)).getSessionArtifactStorageBytes(companyId);
    }

    @Test
    @DisplayName("shouldChargeStorage: Should return true for audio files")
    void testShouldChargeStorage_AudioFiles() {
        // Given: Audio file extensions
        String[] audioExtensions = { "wav", "mp3", "m4a", "aac", "flac", "ogg", "wma", "opus", "webm" };

        for (String extension : audioExtensions) {
            // When: Check if should charge
            boolean result = walletStoragePolicy.shouldChargeStorage(extension);

            // Then: Should return true
            assertThat(result).as("Extension: %s", extension).isTrue();
        }
    }

    @Test
    @DisplayName("shouldChargeStorage: Should return true for document files")
    void testShouldChargeStorage_DocumentFiles() {
        // Given: Document file extensions
        String[] documentExtensions = { "pdf", "doc", "docx", "hwp", "txt" };

        for (String extension : documentExtensions) {
            // When: Check if should charge
            boolean result = walletStoragePolicy.shouldChargeStorage(extension);

            // Then: Should return true
            assertThat(result).as("Extension: %s", extension).isTrue();
        }
    }

    @Test
    @DisplayName("shouldChargeStorage: Should return false for non-chargeable files")
    void testShouldChargeStorage_NonChargeableFiles() {
        // Given: Non-chargeable file extensions
        String[] nonChargeableExtensions = { "jpg", "jpeg", "png", "gif", "zip", "rar", "exe", "dll" };

        for (String extension : nonChargeableExtensions) {
            // When: Check if should charge
            boolean result = walletStoragePolicy.shouldChargeStorage(extension);

            // Then: Should return false
            assertThat(result).as("Extension: %s", extension).isFalse();
        }
    }

    @Test
    @DisplayName("shouldChargeStorage: Should return false for null extension")
    void testShouldChargeStorage_NullExtension() {
        // Given: null extension
        String extension = null;

        // When: Check if should charge
        boolean result = walletStoragePolicy.shouldChargeStorage(extension);

        // Then: Should return false
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("shouldChargeStorage: Should be case-insensitive")
    void testShouldChargeStorage_CaseInsensitive() {
        // Given: Audio file extension in uppercase
        String extension = "WAV";

        // When: Check if should charge
        boolean result = walletStoragePolicy.shouldChargeStorage(extension);

        // Then: Should return true (case-insensitive)
        assertThat(result).isTrue();
    }
}
