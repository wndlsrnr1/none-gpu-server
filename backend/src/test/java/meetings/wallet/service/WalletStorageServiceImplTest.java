package meetings.wallet.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.wallet.policy.WalletStoragePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link WalletStorageServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet storage service
 * implementation class.
 * It tests the {@link WalletStorageServiceImpl} class which implements the
 * {@link WalletStorageService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@DisplayName("Wallet Storage Service Implementation Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletStorageServiceImpl.class })
class WalletStorageServiceImplTest {

    @MockBean
    private WalletService walletService;

    @MockBean
    private WalletStoragePolicy walletStoragePolicy;

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @Autowired
    private WalletStorageService walletStorageService;

    private Long companyId;
    private Long fileId;
    private File file;

    @BeforeEach
    void setUp() {
        companyId = 100L;
        fileId = 200L;

        file = File.builder()
                .filePath("sessions/100/audio.wav")
                .sizeBytes(1048576L) // 1MB
                .extension("wav")
                .status(FileStatus.AVAILABLE)
                .build();
        file.setId(fileId);
    }

    @Test
    @DisplayName("deductStorageForFile: Should deduct storage successfully for subscribed company")
    void testDeductStorageForFile_SubscribedSuccess() {
        // Given: Subscribed company with file
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File")).thenReturn(file);
        doNothing().when(walletService).useStorage(eq(companyId), eq(1048576L));

        // When: Deduct storage for file
        walletStorageService.deductStorageForFile(companyId, fileId);

        // Then: Should call WalletService.useStorage
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, times(1)).useStorage(eq(companyId), eq(1048576L));
    }

    @Test
    @DisplayName("deductStorageForFile: Should skip deduction for non-subscribed company")
    void testDeductStorageForFile_NonSubscribed() {
        // Given: Non-subscribed company
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(false);

        // When: Deduct storage for file
        walletStorageService.deductStorageForFile(companyId, fileId);

        // Then: Should skip deduction (no WalletService calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, never()).requireAvailableFile(any(), any());
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("deductStorageForFile: Should throw exception when file not found")
    void testDeductStorageForFile_FileNotFound() {
        // Given: File does not exist
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File"))
                .thenThrow(new ClientException(ErrorCode.NOT_FOUND, "File not found. fileId=" + fileId));

        // When/Then: Should throw NOT_FOUND exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageService.deductStorageForFile(companyId, fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("File not found");
        assertThat(exception.getMessage()).contains("fileId=" + fileId);

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("deductStorageForFile: Should skip deduction when sizeBytes is null")
    void testDeductStorageForFile_NullSizeBytes() {
        // Given: File with null sizeBytes
        File fileWithNullSize = File.builder()
                .filePath("sessions/100/audio.wav")
                .sizeBytes(null)
                .extension("wav")
                .status(FileStatus.AVAILABLE)
                .build();
        fileWithNullSize.setId(fileId);

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File")).thenReturn(fileWithNullSize);

        // When: Deduct storage for file
        walletStorageService.deductStorageForFile(companyId, fileId);

        // Then: Should skip deduction (no WalletService calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("deductStorageForFile: Should skip deduction when sizeBytes is zero")
    void testDeductStorageForFile_ZeroSizeBytes() {
        // Given: File with zero sizeBytes
        File fileWithZeroSize = File.builder()
                .filePath("sessions/100/audio.wav")
                .sizeBytes(0L)
                .extension("wav")
                .status(FileStatus.AVAILABLE)
                .build();
        fileWithZeroSize.setId(fileId);

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File")).thenReturn(fileWithZeroSize);

        // When: Deduct storage for file
        walletStorageService.deductStorageForFile(companyId, fileId);

        // Then: Should skip deduction (no WalletService calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("deductStorageForFile: Should re-throw ClientException when WalletService.useStorage fails")
    void testDeductStorageForFile_WalletServiceClientException() {
        // Given: WalletService.useStorage throws ClientException
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File")).thenReturn(file);
        doThrow(new ClientException(ErrorCode.INSUFFICIENT_BALANCE, "Insufficient storage capacity"))
                .when(walletService).useStorage(eq(companyId), eq(1048576L));

        // When/Then: Should re-throw ClientException
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageService.deductStorageForFile(companyId, fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, times(1)).useStorage(eq(companyId), eq(1048576L));
    }

    @Test
    @DisplayName("deductStorageForFile: Should not throw exception for unexpected errors")
    void testDeductStorageForFile_UnexpectedException() {
        // Given: WalletService.useStorage throws unexpected exception
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(fileLifecycleService.requireAvailableFile(fileId, "File")).thenReturn(file);
        doThrow(new RuntimeException("Unexpected database error"))
                .when(walletService).useStorage(eq(companyId), eq(1048576L));

        // When: Deduct storage for file
        walletStorageService.deductStorageForFile(companyId, fileId);

        // Then: Should not throw exception (only logs error)
        // Method should complete without throwing
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, times(1)).requireAvailableFile(fileId, "File");
        verify(walletService, times(1)).useStorage(eq(companyId), eq(1048576L));
    }

    @Test
    @DisplayName("returnStorageForFile: Should skip return for subscribed company")
    void testReturnStorageForFile_Subscribed() {
        // Given: Subscribed company
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);

        // When: Return storage for file
        walletStorageService.returnStorageForFile(companyId, fileId);

        // Then: Should skip return (no WalletService calls)
        // Note: File is already deleted, so we can't get its size
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, never()).requireAvailableFile(any(), any());
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("returnStorageForFile: Should skip return for non-subscribed company")
    void testReturnStorageForFile_NonSubscribed() {
        // Given: Non-subscribed company
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(false);

        // When: Return storage for file
        walletStorageService.returnStorageForFile(companyId, fileId);

        // Then: Should skip return (no calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(fileLifecycleService, never()).requireAvailableFile(any(), any());
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should deduct totalUsage when totalUsage <= currentStorage")
    void testRecalculateAndDeductStorage_TotalUsageLessThanOrEqualCurrentStorage() {
        // Given: Subscribed company with totalUsage <= currentStorage
        Long totalUsage = 524288000L; // 500MB
        Long currentStorage = 1073741824L; // 1GB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(totalUsage);
        when(walletService.getWallet(companyId)).thenReturn(
                meetings.wallet.service.model.WalletDto.builder()
                        .storageBytes(currentStorage)
                        .build());
        doNothing().when(walletService).useStorage(eq(companyId), eq(totalUsage));

        // When: Recalculate and deduct storage
        walletStorageService.recalculateAndDeductStorage(companyId);

        // Then: Should deduct totalUsage
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletService, times(1)).useStorage(eq(companyId), eq(totalUsage));
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should deduct currentStorage when totalUsage > currentStorage")
    void testRecalculateAndDeductStorage_TotalUsageGreaterThanCurrentStorage() {
        // Given: Subscribed company with totalUsage > currentStorage
        Long totalUsage = 2147483648L; // 2GB
        Long currentStorage = 1073741824L; // 1GB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(totalUsage);
        when(walletService.getWallet(companyId)).thenReturn(
                meetings.wallet.service.model.WalletDto.builder()
                        .storageBytes(currentStorage)
                        .build());
        doNothing().when(walletService).useStorage(eq(companyId), eq(currentStorage));

        // When: Recalculate and deduct storage
        walletStorageService.recalculateAndDeductStorage(companyId);

        // Then: Should deduct currentStorage (all available)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletService, times(1)).useStorage(eq(companyId), eq(currentStorage));
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should skip deduction when totalUsage is zero")
    void testRecalculateAndDeductStorage_ZeroTotalUsage() {
        // Given: Subscribed company with totalUsage == 0
        Long totalUsage = 0L;
        Long currentStorage = 1073741824L; // 1GB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(totalUsage);
        when(walletService.getWallet(companyId)).thenReturn(
                meetings.wallet.service.model.WalletDto.builder()
                        .storageBytes(currentStorage)
                        .build());

        // When: Recalculate and deduct storage
        walletStorageService.recalculateAndDeductStorage(companyId);

        // Then: Should skip deduction (no WalletService.useStorage calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should skip recalculation for non-subscribed company")
    void testRecalculateAndDeductStorage_NonSubscribed() {
        // Given: Non-subscribed company
        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(false);

        // When: Recalculate and deduct storage
        walletStorageService.recalculateAndDeductStorage(companyId);

        // Then: Should skip recalculation (no calls)
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, never()).calculateTotalStorageUsage(any());
        verify(walletService, never()).getWallet(any());
        verify(walletService, never()).useStorage(any(), any());
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should re-throw ClientException when WalletService.useStorage fails")
    void testRecalculateAndDeductStorage_WalletServiceClientException() {
        // Given: WalletService.useStorage throws ClientException
        Long totalUsage = 524288000L; // 500MB
        Long currentStorage = 1073741824L; // 1GB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(totalUsage);
        when(walletService.getWallet(companyId)).thenReturn(
                meetings.wallet.service.model.WalletDto.builder()
                        .storageBytes(currentStorage)
                        .build());
        doThrow(new ClientException(ErrorCode.INSUFFICIENT_BALANCE, "Insufficient storage capacity"))
                .when(walletService).useStorage(eq(companyId), eq(totalUsage));

        // When/Then: Should re-throw ClientException
        ClientException exception = assertThrows(ClientException.class,
                () -> walletStorageService.recalculateAndDeductStorage(companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");

        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletService, times(1)).useStorage(eq(companyId), eq(totalUsage));
    }

    @Test
    @DisplayName("recalculateAndDeductStorage: Should not throw exception for unexpected errors")
    void testRecalculateAndDeductStorage_UnexpectedException() {
        // Given: WalletService.useStorage throws unexpected exception
        Long totalUsage = 524288000L; // 500MB
        Long currentStorage = 1073741824L; // 1GB

        when(walletStoragePolicy.isSubscribed(companyId)).thenReturn(true);
        when(walletStoragePolicy.calculateTotalStorageUsage(companyId)).thenReturn(totalUsage);
        when(walletService.getWallet(companyId)).thenReturn(
                meetings.wallet.service.model.WalletDto.builder()
                        .storageBytes(currentStorage)
                        .build());
        doThrow(new RuntimeException("Unexpected database error"))
                .when(walletService).useStorage(eq(companyId), eq(totalUsage));

        // When: Recalculate and deduct storage
        walletStorageService.recalculateAndDeductStorage(companyId);

        // Then: Should not throw exception (only logs error)
        // Method should complete without throwing
        verify(walletStoragePolicy, times(1)).isSubscribed(companyId);
        verify(walletStoragePolicy, times(1)).calculateTotalStorageUsage(companyId);
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletService, times(1)).useStorage(eq(companyId), eq(totalUsage));
    }
}
