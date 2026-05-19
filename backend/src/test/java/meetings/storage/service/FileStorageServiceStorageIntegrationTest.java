package meetings.storage.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.config.StoragePolicyConfig;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.model.FileDto;
import meetings.storage.util.AudioMetadataExtractor;
import meetings.storage.util.FileTypeClassifier;
import meetings.storage.validator.FileValidator;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.WalletStorageService;
import meetings.wallet.validator.WalletStorageValidator;
import org.mockito.MockedStatic;
import org.junit.jupiter.api.BeforeEach;

import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Integration test class for validating FileStorageService and
 * WalletStorageService integration.
 * 
 * <p>
 * This test class contains integration tests for storage validation and
 * deduction
 * when files are saved or deleted.
 * It tests the interaction between FileStorageService, WalletStorageValidator,
 * and WalletStorageService.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects for external dependencies (SessionRepository,
 * WalletService)</li>
 * <li>Uses temporary directory for filesystem operations</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates actual service interactions</li>
 * </ul>
 */
@DisplayName("File Storage Service Storage Integration Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { FileStorageServiceImpl.class })
class FileStorageServiceStorageIntegrationTest {

        @MockBean
        private FileRepository fileRepository;

        @MockBean
        private FileValidator fileValidator;

        @MockBean
        private StoragePaths storagePaths;

        @MockBean
        private StoragePolicyConfig policyConfig;

        @MockBean
        private WalletStorageValidator walletStorageValidator;

        @MockBean
        private WalletStorageService walletStorageService;

        @MockBean
        private SessionRepository sessionRepository;

        @MockBean
        private PlatformTransactionManager transactionManager;

        @Autowired
        private FileStorageService fileStorageService;

        @TempDir
        Path tempDir;

        private Long companyId;
        private Long sessionId;
        private Long userId;
        private Session session;
        private Company company;
        private User user;
        private String sessionFilePath;
        private MockMultipartFile mockFile;
        private File fileEntity;
        private Long fileId;

        @BeforeEach
        void setUp() {
                companyId = 100L;
                sessionId = 200L;
                userId = 400L;
                fileId = 300L;
                sessionFilePath = "sessions/%d/audio.wav".formatted(sessionId);

                company = Company.builder()
                                .name("Test Company")
                                .build();
                company.setId(companyId);

                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("password")
                                .build();
                user.setId(userId);

                session = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .status(SessionStatus.TEMP_CREATED)
                                .build();
                session.setId(sessionId);

                fileEntity = File.builder()
                                .filePath(sessionFilePath)
                                .sizeBytes(1048576L) // 1MB
                                .extension("wav")
                                .status(FileStatus.AVAILABLE)
                                .build();
                fileEntity.setId(fileId);

                // Create mock file with 1MB size for consistent testing
                byte[] fileContent = new byte[1048576]; // 1MB
                Arrays.fill(fileContent, (byte) 0);
                mockFile = new MockMultipartFile(
                                "file",
                                "audio.wav",
                                "audio/wav",
                                fileContent);

                when(storagePaths.root()).thenReturn(tempDir);
                when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                                .thenReturn(new SimpleTransactionStatus());
                when(policyConfig.getMaxFileSize()).thenReturn(3L * 1024 * 1024 * 1024); // 3GB
                when(policyConfig.getAllowedExtensions()).thenReturn(Set.of(
                                "wav", "mp3", "m4a", "aac", "flac", "ogg", "wma", "opus", "webm",
                                "pdf", "doc", "docx", "txt"));
                doNothing().when(fileValidator).validateFileSize(any(), any());
                doNothing().when(fileValidator).validateFileExtension(any(), any());
        }

        @Test
        @DisplayName("saveFile: Should validate and deduct storage for subscribed company with chargeable file")
        void testSaveFile_SubscribedChargeableFile() {
                // Given: Subscribed company with chargeable file (audio)
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                when(fileRepository.save(any(File.class))).thenReturn(fileEntity);
                doNothing().when(walletStorageValidator).validateStorageBeforeSave(eq(companyId), eq(1048576L));
                doNothing().when(walletStorageService).deductStorageForFile(eq(companyId), any(Long.class));

                // Mock AudioMetadataExtractor for audio files
                try (MockedStatic<AudioMetadataExtractor> mockedExtractor = mockStatic(AudioMetadataExtractor.class)) {
                        mockedExtractor.when(() -> AudioMetadataExtractor.extractDuration(any(Path.class)))
                                        .thenReturn(600L); // 10 minutes

                        // When: Save file
                        FileDto result = fileStorageService.saveFile(mockFile, sessionFilePath);

                        // Then: Should validate and deduct storage
                        assertThat(result).isNotNull();
                        assertThat(result.getFilePath()).isEqualTo(sessionFilePath);

                        verify(sessionRepository, times(1)).findById(sessionId);
                        verify(walletStorageValidator, times(1)).validateStorageBeforeSave(eq(companyId), eq(1048576L));
                        verify(fileRepository, times(1)).save(any(File.class));
                        verify(walletStorageService, times(1)).deductStorageForFile(eq(companyId), any(Long.class));
                }
        }

        @Test
        @DisplayName("saveFile: Should skip validation and deduction for non-chargeable file")
        void testSaveFile_NonChargeableFile() {
                // Given: Non-chargeable file (jpg)
                String nonChargeableFilePath = "sessions/%d/image.jpg".formatted(sessionId);
                MockMultipartFile imageFile = new MockMultipartFile(
                                "file",
                                "image.jpg",
                                "image/jpeg",
                                "test image content".getBytes());

                File imageFileEntity = File.builder()
                                .filePath(nonChargeableFilePath)
                                .sizeBytes(512000L) // 500KB
                                .extension("jpg")
                                .status(FileStatus.AVAILABLE)
                                .build();
                imageFileEntity.setId(fileId);

                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                when(fileRepository.save(any(File.class))).thenReturn(imageFileEntity);

                // When: Save file
                FileDto result = fileStorageService.saveFile(imageFile, nonChargeableFilePath);

                // Then: Should skip validation and deduction
                assertThat(result).isNotNull();
                assertThat(result.getFilePath()).isEqualTo(nonChargeableFilePath);

                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageValidator, never()).validateStorageBeforeSave(any(), any());
                verify(fileRepository, times(1)).save(any(File.class));
                verify(walletStorageService, never()).deductStorageForFile(any(), any());
        }

        @Test
        @DisplayName("saveFile: Should skip validation and deduction for non-subscribed company")
        void testSaveFile_NonSubscribedCompany() {
                // Given: Non-subscribed company (no session found or no company)
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.empty());
                when(fileRepository.save(any(File.class))).thenReturn(fileEntity);

                // When: Save file
                FileDto result = fileStorageService.saveFile(mockFile, sessionFilePath);

                // Then: Should skip validation and deduction (companyId is null)
                assertThat(result).isNotNull();
                assertThat(result.getFilePath()).isEqualTo(sessionFilePath);

                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageValidator, never()).validateStorageBeforeSave(any(), any());
                verify(fileRepository, times(1)).save(any(File.class));
                verify(walletStorageService, never()).deductStorageForFile(any(), any());
        }

        @Test
        @DisplayName("saveFile: Should throw exception when storage validation fails")
        void testSaveFile_StorageValidationFails() {
                // Given: Storage validation fails (insufficient storage)
                // Note: Validation happens BEFORE filesystem save, so no file is saved
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                doThrow(new ClientException(ErrorCode.INSUFFICIENT_BALANCE, "Insufficient storage capacity"))
                                .when(walletStorageValidator).validateStorageBeforeSave(eq(companyId), eq(1048576L));

                // When/Then: Should throw INSUFFICIENT_BALANCE exception
                // Note: Validation happens before filesystem save, so ClientException is thrown
                // directly
                // ClientException extends RuntimeException, so it propagates without being
                // caught
                ClientException exception = assertThrows(ClientException.class,
                                () -> fileStorageService.saveFile(mockFile, sessionFilePath));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
                assertThat(exception.getMessage()).contains("Insufficient storage capacity");

                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageValidator, times(1)).validateStorageBeforeSave(eq(companyId), eq(1048576L));
                // No filesystem save or DB save occurs when validation fails
                verify(fileRepository, never()).save(any(File.class));
                verify(walletStorageService, never()).deductStorageForFile(any(), any());
        }

        @Test
        @DisplayName("saveFile: Should succeed even when storage deduction fails")
        void testSaveFile_StorageDeductionFails() {
                // Given: Storage deduction fails but file save should succeed
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                when(fileRepository.save(any(File.class))).thenReturn(fileEntity);
                doNothing().when(walletStorageValidator).validateStorageBeforeSave(eq(companyId), eq(1048576L));
                doThrow(new RuntimeException("Storage deduction failed"))
                                .when(walletStorageService).deductStorageForFile(eq(companyId), any(Long.class));

                // Mock AudioMetadataExtractor for audio files
                try (MockedStatic<AudioMetadataExtractor> mockedExtractor = mockStatic(AudioMetadataExtractor.class)) {
                        mockedExtractor.when(() -> AudioMetadataExtractor.extractDuration(any(Path.class)))
                                        .thenReturn(600L); // 10 minutes

                        // When: Save file
                        FileDto result = fileStorageService.saveFile(mockFile, sessionFilePath);

                        // Then: Should succeed (file saved, deduction failure logged but not thrown)
                        assertThat(result).isNotNull();
                        assertThat(result.getFilePath()).isEqualTo(sessionFilePath);

                        verify(sessionRepository, times(1)).findById(sessionId);
                        verify(walletStorageValidator, times(1)).validateStorageBeforeSave(eq(companyId), eq(1048576L));
                        verify(fileRepository, times(1)).save(any(File.class));
                        verify(walletStorageService, times(1)).deductStorageForFile(eq(companyId), any(Long.class));
                }
        }

        @Test
        @DisplayName("deleteFile: Should return storage for subscribed company with chargeable file")
        void testDeleteFile_SubscribedChargeableFile() {
                // Given: Subscribed company with chargeable file
                when(fileRepository.findById(fileId)).thenReturn(Optional.of(fileEntity));
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                doNothing().when(walletStorageService).returnStorageForFile(eq(companyId), eq(fileId));

                // When: Delete file
                fileStorageService.deleteFile(fileId);

                // Then: Should return storage
                verify(fileRepository, times(1)).findById(fileId);
                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageService, times(1)).returnStorageForFile(eq(companyId), eq(fileId));
                verify(fileRepository, never()).delete(any(File.class));
                assertThat(fileEntity.getStatus()).isEqualTo(FileStatus.DELETED);
                assertThat(fileEntity.getDeletedAt()).isNotNull();
        }

        @Test
        @DisplayName("deleteFile: Should skip return for non-subscribed company")
        void testDeleteFile_NonSubscribedCompany() {
                // Given: Non-subscribed company (no session found)
                when(fileRepository.findById(fileId)).thenReturn(Optional.of(fileEntity));
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.empty());

                // When: Delete file
                fileStorageService.deleteFile(fileId);

                // Then: Should skip return (companyId is null)
                verify(fileRepository, times(1)).findById(fileId);
                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageService, never()).returnStorageForFile(any(), any());
                verify(fileRepository, never()).delete(any(File.class));
                assertThat(fileEntity.getStatus()).isEqualTo(FileStatus.DELETED);
                assertThat(fileEntity.getDeletedAt()).isNotNull();
        }

        @Test
        @DisplayName("deleteFile: Should skip return for non-chargeable file")
        void testDeleteFile_NonChargeableFile() {
                // Given: Non-chargeable file (jpg)
                File imageFile = File.builder()
                                .filePath("sessions/%d/image.jpg".formatted(sessionId))
                                .sizeBytes(512000L)
                                .extension("jpg")
                                .status(FileStatus.AVAILABLE)
                                .build();
                imageFile.setId(fileId);

                when(fileRepository.findById(fileId)).thenReturn(Optional.of(imageFile));
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

                // When: Delete file
                fileStorageService.deleteFile(fileId);

                // Then: Should skip return (not chargeable)
                verify(fileRepository, times(1)).findById(fileId);
                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageService, never()).returnStorageForFile(any(), any());
                verify(fileRepository, never()).delete(any(File.class));
                assertThat(imageFile.getStatus()).isEqualTo(FileStatus.DELETED);
                assertThat(imageFile.getDeletedAt()).isNotNull();
        }

        @Test
        @DisplayName("deleteFile: Should succeed even when storage return fails")
        void testDeleteFile_StorageReturnFails() {
                // Given: Storage return fails but file delete should succeed
                when(fileRepository.findById(fileId)).thenReturn(Optional.of(fileEntity));
                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                doThrow(new RuntimeException("Storage return failed"))
                                .when(walletStorageService).returnStorageForFile(eq(companyId), eq(fileId));

                // When: Delete file
                fileStorageService.deleteFile(fileId);

                // Then: Should succeed (file deleted, return failure logged but not thrown)
                verify(fileRepository, times(1)).findById(fileId);
                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageService, times(1)).returnStorageForFile(eq(companyId), eq(fileId));
                verify(fileRepository, never()).delete(any(File.class));
                assertThat(fileEntity.getStatus()).isEqualTo(FileStatus.DELETED);
                assertThat(fileEntity.getDeletedAt()).isNotNull();
        }

        @Test
        @DisplayName("saveFile: Should handle document files correctly")
        void testSaveFile_DocumentFile() {
                // Given: Document file (pdf) - not audio, so no AudioMetadataExtractor call
                String documentFilePath = "sessions/%d/document.pdf".formatted(sessionId);
                // Create mock file with 2MB size for consistent testing
                byte[] pdfContent = new byte[2048000]; // 2MB
                Arrays.fill(pdfContent, (byte) 0);
                MockMultipartFile pdfFile = new MockMultipartFile(
                                "file",
                                "document.pdf",
                                "application/pdf",
                                pdfContent);

                File pdfFileEntity = File.builder()
                                .filePath(documentFilePath)
                                .sizeBytes(2048000L) // 2MB
                                .extension("pdf")
                                .status(FileStatus.AVAILABLE)
                                .build();
                pdfFileEntity.setId(fileId);

                when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
                when(fileRepository.save(any(File.class))).thenReturn(pdfFileEntity);
                doNothing().when(walletStorageValidator).validateStorageBeforeSave(eq(companyId), eq(2048000L));
                doNothing().when(walletStorageService).deductStorageForFile(eq(companyId), any(Long.class));

                // When: Save file
                FileDto result = fileStorageService.saveFile(pdfFile, documentFilePath);

                // Then: Should validate and deduct storage (document files are chargeable)
                assertThat(result).isNotNull();
                assertThat(result.getFilePath()).isEqualTo(documentFilePath);

                verify(sessionRepository, times(1)).findById(sessionId);
                verify(walletStorageValidator, times(1)).validateStorageBeforeSave(eq(companyId), eq(2048000L));
                verify(fileRepository, times(1)).save(any(File.class));
                verify(walletStorageService, times(1)).deductStorageForFile(eq(companyId), any(Long.class));
        }
}
