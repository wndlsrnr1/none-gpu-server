package meetings.wallet.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.policy.WalletStoragePolicy;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link WalletStorageValidator}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet storage validator
 * component.
 * It tests the {@link WalletStorageValidator} class which validates wallet storage
 * capacity before file save operations.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without real dependencies</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@DisplayName("Wallet Storage Validator Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletStorageValidator.class })
class WalletStorageValidatorTest {

    @MockBean
    private WalletService walletService;

    @MockBean
    private WalletStoragePolicy walletStoragePolicy;

    @Autowired
    private WalletStorageValidator walletStorageValidator;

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
    @DisplayName("validateStorageBeforeSave: Should pass for subscribed company with sufficient storage")
    void testValidateStorageBeforeSave_SubscribedSufficientStorage() {
        // Given: Subscribed company with sufficient storage
        Long fileSizeBytes = 1048576L; // 1MB
        Long currentUsage = 524288000L; // 500MB
        Long availableStorage = 1073741824L; // 1GB
        // required = 500MB + 1MB = 501MB < 1GB (sufficient)

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should pass without exception
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should throw exception for subscribed company with insufficient storage")
    void testValidateStorageBeforeSave_SubscribedInsufficientStorage() {
        // Given: Subscribed company with insufficient storage
        Long fileSizeBytes = 1048576L; // 1MB
        Long currentUsage = 1073741824L; // 1GB (all used)
        Long availableStorage = 1073741824L; // 1GB
        // required = 1GB + 1MB = 1GB + 1MB > 1GB (insufficient)

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When/Then: Should throw INSUFFICIENT_BALANCE exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");
        assertThat(exception.getMessage()).contains("required=");
        assertThat(exception.getMessage()).contains("available=");
        assertThat(exception.getMessage()).contains("currentUsage=");

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should skip validation for non-subscribed company")
    void testValidateStorageBeforeSave_NonSubscribed() {
        // Given: Non-subscribed company
        Long fileSizeBytes = 1048576L; // 1MB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(false);

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should skip validation (no WalletService calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, never()).getWallet(any());
        verify(walletStoragePolicy, never()).calculateTotalStorageUsage(any());
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should skip validation for null fileSizeBytes")
    void testValidateStorageBeforeSave_NullFileSizeBytes() {
        // Given: null fileSizeBytes
        Long fileSizeBytes = null;

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should skip validation (no calls)
        verify(walletStoragePolicy, never()).isSubscribed(any());
        verify(walletService, never()).getWallet(any());
        verify(walletStoragePolicy, never()).calculateTotalStorageUsage(any());
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should skip validation for zero fileSizeBytes")
    void testValidateStorageBeforeSave_ZeroFileSizeBytes() {
        // Given: 0 fileSizeBytes
        Long fileSizeBytes = 0L;

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should skip validation (no calls)
        verify(walletStoragePolicy, never()).isSubscribed(any());
        verify(walletService, never()).getWallet(any());
        verify(walletStoragePolicy, never()).calculateTotalStorageUsage(any());
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should throw exception when currentUsage + newFileSize > availableStorage")
    void testValidateStorageBeforeSave_ExceedsAvailableStorage() {
        // Given: Current usage + new file size exceeds available storage
        Long fileSizeBytes = 524288000L; // 500MB
        Long currentUsage = 600000000L; // ~572MB
        Long availableStorage = 1073741824L; // 1GB
        // required = 572MB + 500MB = 1072MB > 1GB (exceeds)

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When/Then: Should throw INSUFFICIENT_BALANCE exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should pass when currentUsage + newFileSize == availableStorage")
    void testValidateStorageBeforeSave_ExactMatch() {
        // Given: Current usage + new file size equals available storage
        Long fileSizeBytes = 524288000L; // 500MB
        Long currentUsage = 524288000L; // 500MB
        Long availableStorage = 1073741824L; // 1GB
        // required = 500MB + 500MB = 1GB == 1GB (exact match)

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should pass without exception
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should pass when currentUsage + newFileSize < availableStorage")
    void testValidateStorageBeforeSave_BelowAvailableStorage() {
        // Given: Current usage + new file size less than available storage
        Long fileSizeBytes = 1048576L; // 1MB
        Long currentUsage = 104857600L; // 100MB
        Long availableStorage = 1073741824L; // 1GB
        // required = 100MB + 1MB = 101MB < 1GB (below)

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(subscribedWallet);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When: Validate storage
        walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes);

        // Then: Should pass without exception
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }

    @Test
    @DisplayName("validateStorageBeforeSave: Should handle null storageBytes from wallet")
    void testValidateStorageBeforeSave_NullStorageBytes() {
        // Given: Wallet with null storageBytes (treated as 0)
        Long fileSizeBytes = 1048576L; // 1MB
        Long currentUsage = 0L;
        WalletDto walletWithNullStorage = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .storageBytes(null)
                .storageExpiresAt(LocalDateTime.now().plusDays(30))
                .build();

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletService.getWallet(companyId)).thenReturn(walletWithNullStorage);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(currentUsage);

        // When/Then: Should throw INSUFFICIENT_BALANCE exception (available = 0)
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageValidator.validateStorageBeforeSave(companyId, fileSizeBytes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
    }
}
