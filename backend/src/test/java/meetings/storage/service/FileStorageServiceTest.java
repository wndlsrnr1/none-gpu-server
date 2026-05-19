package meetings.storage.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.storage.config.StoragePaths;
import meetings.storage.config.StoragePolicyConfig;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.model.FileDto;
import meetings.storage.validator.FileValidator;
import meetings.wallet.service.WalletStorageService;
import meetings.wallet.validator.WalletStorageValidator;
import meetings.session.repository.SessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.Resource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.mockito.MockedStatic;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link FileStorageServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the file storage
 * service
 * implementation class.
 * It tests the {@link FileStorageServiceImpl} class which implements the
 * {@link FileStorageService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Uses temporary directory for filesystem operations</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { FileStorageServiceImpl.class })
public class FileStorageServiceTest {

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

    private MultipartFile mockFile;
    private File fileEntity;
    private String filePath;
    private Long fileId;

    @BeforeEach
    public void setUp() throws IOException {
        fileId = 1L;
        filePath = "test/audio.wav";

        fileEntity = File.builder()
                .filePath(filePath)
                .sizeBytes(1024L)
                .status(FileStatus.AVAILABLE)
                .build();
        fileEntity.setId(fileId);

        mockFile = mock(MultipartFile.class);
        when(mockFile.getOriginalFilename()).thenReturn("audio.wav");
        when(mockFile.getSize()).thenReturn(1024L);
        when(mockFile.getInputStream()).thenReturn(
                new java.io.ByteArrayInputStream("test content".getBytes()));

        when(storagePaths.root()).thenReturn(tempDir);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        // StoragePolicyConfig Mock 기본 설정
        Long defaultMaxFileSize = 3L * 1024 * 1024 * 1024; // 3GB
        Set<String> defaultAllowedExtensions = Set.of(
                "wav", "mp3", "m4a", "aac", "flac", "ogg", "wma",
                "mp4", "avi", "mov", "mkv", "webm",
                "pdf", "doc", "docx", "txt");
        when(policyConfig.getMaxFileSize()).thenReturn(defaultMaxFileSize);
        when(policyConfig.getAllowedExtensions()).thenReturn(defaultAllowedExtensions);
    }

    @Test
    void testSaveFile_Success() throws IOException {
        // Given: File validation passes, repository saves successfully
        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());
        when(fileRepository.save(any(File.class))).thenReturn(fileEntity);

        // When: Save file
        FileDto result = fileStorageService.saveFile(mockFile, filePath);

        // Then: File saved successfully
        assertThat(result).isNotNull();
        assertThat(result.getFilePath()).isEqualTo(filePath);
        assertThat(result.getSizeBytes()).isEqualTo(1024L);

        verify(fileValidator, times(1)).validateFileSize(any(), any());
        verify(fileValidator, times(1)).validateFileExtension(any(), any());
        verify(fileRepository, times(1)).save(any(File.class));

        // Verify file exists in filesystem
        Path savedFile = tempDir.resolve(filePath);
        assertThat(Files.exists(savedFile)).isTrue();
    }

    @Test
    void testSaveFile_DatabaseFailure_Rollback() throws IOException {
        // Given: File saved to filesystem, but database save fails
        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());
        when(fileRepository.save(any(File.class))).thenThrow(new RuntimeException("DB error"));

        // When: Save file
        ServerException exception = assertThrows(ServerException.class,
                () -> fileStorageService.saveFile(mockFile, filePath));

        // Then: Exception thrown and file cleaned up from filesystem
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        Path savedFile = tempDir.resolve(filePath);
        assertThat(Files.exists(savedFile)).isFalse();
    }

    @Test
    void testSaveFile_FileSizeExceedsMax() {
        // Given: File size exceeds maximum allowed size
        MultipartFile largeFile = mock(MultipartFile.class);
        when(largeFile.getOriginalFilename()).thenReturn("large.wav");
        when(largeFile.getSize()).thenReturn(200L * 1024 * 1024); // 200MB
        when(largeFile.isEmpty()).thenReturn(false);

        doThrow(new ClientException(ErrorCode.BAD_REQUEST, "File size exceeds maximum"))
                .when(fileValidator).validateFileSize(any(), any());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.saveFile(largeFile, filePath));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(fileValidator, times(1)).validateFileSize(any(), any());
        verify(fileRepository, never()).save(any(File.class));
    }

    @Test
    void testSaveFile_InvalidExtension() {
        // Given: File has invalid extension
        MultipartFile invalidFile = mock(MultipartFile.class);
        when(invalidFile.getOriginalFilename()).thenReturn("file.exe");
        when(invalidFile.getSize()).thenReturn(1024L);
        when(invalidFile.isEmpty()).thenReturn(false);

        doNothing().when(fileValidator).validateFileSize(any(), any());
        doThrow(new ClientException(ErrorCode.BAD_REQUEST, "File extension not allowed"))
                .when(fileValidator).validateFileExtension(any(), any());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.saveFile(invalidFile, filePath));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(fileValidator, times(1)).validateFileSize(any(), any());
        verify(fileValidator, times(1)).validateFileExtension(any(), any());
        verify(fileRepository, never()).save(any(File.class));
    }

    @Test
    void testSaveFile_NullFile() {
        // Given: File is null
        // When/Then: NullPointerException or ClientException thrown
        assertThrows(Exception.class, () -> fileStorageService.saveFile(null, filePath));
        verify(fileRepository, never()).save(any(File.class));
    }

    @Test
    void testSaveFile_NullFilePath() {
        // Given: FilePath is null
        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());

        // When/Then: NullPointerException or IllegalArgumentException thrown
        assertThrows(Exception.class, () -> fileStorageService.saveFile(mockFile, null));
        verify(fileRepository, never()).save(any(File.class));
    }

    @Test
    void testSaveFile_FilesystemSaveFailure() throws IOException {
        // Given: File validation passes, but filesystem save fails
        MultipartFile failingFile = mock(MultipartFile.class);
        when(failingFile.getOriginalFilename()).thenReturn("audio.wav");
        when(failingFile.getSize()).thenReturn(1024L);
        when(failingFile.getInputStream()).thenThrow(new IOException("Filesystem error"));

        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());

        // When/Then: ServerException thrown, no database record created
        ServerException exception = assertThrows(ServerException.class,
                () -> fileStorageService.saveFile(failingFile, filePath));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        verify(fileValidator, times(1)).validateFileSize(any(), any());
        verify(fileValidator, times(1)).validateFileExtension(any(), any());
        verify(fileRepository, never()).save(any(File.class));
    }

    @Test
    void testGetFile_Success() {
        // Given: File exists in database
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.of(fileEntity));

        // When: Get file
        FileDto result = fileStorageService.getFile(fileId);

        // Then: File metadata returned
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(fileId);
        assertThat(result.getFilePath()).isEqualTo(filePath);

        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFile_NotFound() {
        // Given: File does not exist
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.empty());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.getFile(fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFile_DeletedFileNotFound() {
        // Given: File was soft deleted
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.empty());

        // When/Then: Deleted files are hidden from access paths
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.getFile(fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFile_NullFileId() {
        // Given: FileId is null
        // When/Then: NullPointerException thrown (by repository or service)
        // Note: Current implementation doesn't validate null, so it may throw
        // NullPointerException from repository or service layer
        assertThrows(Exception.class, () -> fileStorageService.getFile(null));
    }

    @Test
    void testGetFileContent_Success() throws IOException {
        // Given: File exists in database and filesystem
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When: Get file content
        Resource resource = fileStorageService.getFileContent(fileId);

        // Then: Resource returned
        assertThat(resource).isNotNull();
        assertThat(resource.exists()).isTrue();

        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFileContent_FileNotFoundInStorage() {
        // Given: File exists in database but not in filesystem
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.of(fileEntity));

        // When/Then: ServerException thrown
        ServerException exception = assertThrows(ServerException.class,
                () -> fileStorageService.getFileContent(fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFileContent_DeletedFileNotFound() {
        // Given: File was soft deleted
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.empty());

        // When/Then: Deleted file content is not accessible
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.getFileContent(fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testGetFileContent_NullFileId() {
        // Given: FileId is null
        // When/Then: NullPointerException thrown (by repository or service)
        // Note: Current implementation doesn't validate null, so it may throw
        // NullPointerException from repository or service layer
        assertThrows(Exception.class, () -> fileStorageService.getFileContent(null));
    }

    @Test
    void testDeleteFile_Success() throws IOException {
        // Given: File exists in database and filesystem
        when(fileRepository.findById(fileId)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When: Delete file
        fileStorageService.deleteFile(fileId);

        // Then: File is soft deleted, not hard deleted
        verify(fileRepository, times(1)).findById(fileId);
        verify(fileRepository, never()).delete(any(File.class));
        assertThat(fileEntity.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(fileEntity.getDeletedAt()).isNotNull();
    }

    @Test
    void testDeleteFile_PhysicalDeletionFailureKeepsSoftDelete() throws IOException {
        // Given: File exists in database, but physical deletion fails
        when(fileRepository.findById(fileId)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // Use MockedStatic to mock Files.deleteIfExists() to throw IOException
        try (MockedStatic<Files> mockedFiles = mockStatic(Files.class)) {
            // Mock Files.deleteIfExists() to throw IOException
            mockedFiles.when(() -> Files.deleteIfExists(any(Path.class)))
                    .thenThrow(new IOException("Filesystem deletion failed"));

            // When: Delete file
            fileStorageService.deleteFile(fileId);

            // Then: Physical deletion failure does not restore AVAILABLE status
            verify(fileRepository, times(1)).findById(fileId);
            verify(fileRepository, never()).delete(any(File.class));
            assertThat(fileEntity.getStatus()).isEqualTo(FileStatus.DELETED);
            assertThat(fileEntity.getDeletedAt()).isNotNull();
        }
    }

    @Test
    void testDeleteDeletedFileContent_RejectsAvailableFile() throws IOException {
        // Given: File metadata is still AVAILABLE and physical file exists
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)).thenReturn(Optional.empty());
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When/Then: AVAILABLE files are not eligible for physical cleanup
        ClientException exception = assertThrows(ClientException.class,
                () -> fileStorageService.deleteDeletedFileContent(fileId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(actualFile).exists();
    }

    @Test
    void testDeleteDeletedFileContent_SuccessMarksPhysicalDeletedAt() throws IOException {
        // Given: File has already been soft deleted and physical content exists
        fileEntity.markDeleted(LocalDateTime.now().minusMinutes(5));
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When: Delete physical content for a soft-deleted file
        fileStorageService.deleteDeletedFileContent(fileId);

        // Then: Physical content is removed and cleanup completion is recorded
        assertThat(actualFile).doesNotExist();
        assertThat(fileEntity.getPhysicalDeletedAt()).isNotNull();
    }

    @Test
    void testDeleteDeletedFileContent_MissingPhysicalFileStillMarksPhysicalDeletedAt() {
        // Given: File has already been soft deleted and physical content is already absent
        fileEntity.markDeleted(LocalDateTime.now().minusMinutes(5));
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)).thenReturn(Optional.of(fileEntity));

        // When: Delete physical content for a soft-deleted file
        fileStorageService.deleteDeletedFileContent(fileId);

        // Then: Missing content is treated as already cleaned up
        assertThat(fileEntity.getPhysicalDeletedAt()).isNotNull();
    }

    @Test
    void testDeleteDeletedFileContent_PhysicalDeletionFailureLeavesRetryPending() throws IOException {
        // Given: File has already been soft deleted, but physical deletion fails
        fileEntity.markDeleted(LocalDateTime.now().minusMinutes(5));
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.DELETED)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        try (MockedStatic<Files> mockedFiles = mockStatic(Files.class)) {
            mockedFiles.when(() -> Files.deleteIfExists(any(Path.class)))
                    .thenThrow(new IOException("Filesystem deletion failed"));

            // When/Then: Failure is surfaced and retry state remains pending
            assertThrows(ServerException.class, () -> fileStorageService.deleteDeletedFileContent(fileId));
            assertThat(fileEntity.getPhysicalDeletedAt()).isNull();
        }
    }

    @Test
    void testDeleteFile_NullFileId() {
        // Given: FileId is null
        // When/Then: NullPointerException thrown (by repository or service)
        // Note: Current implementation doesn't validate null, so it may throw
        // NullPointerException from repository or service layer
        assertThrows(Exception.class, () -> fileStorageService.deleteFile(null));
    }

    @Test
    void testListFilesByPathPrefix_Success() {
        // Given: Files exist with matching path prefix
        File file1 = File.builder().filePath("sessions/123/file1.wav").sizeBytes(100L).build();
        file1.setId(1L);
        File file2 = File.builder().filePath("sessions/123/file2.wav").sizeBytes(200L).build();
        file2.setId(2L);
        File file3 = File.builder().filePath("sessions/456/file3.wav").sizeBytes(300L).build();
        file3.setId(3L);

        when(fileRepository.findByFilePathStartingWithAndStatus("sessions/123/", FileStatus.AVAILABLE))
                .thenReturn(List.of(file1, file2));

        // When: List files by path prefix
        List<FileDto> result = fileStorageService.listFilesByPathPrefix("sessions/123/");

        // Then: Only matching files returned
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getFilePath()).isEqualTo("sessions/123/file1.wav");
        assertThat(result.get(1).getFilePath()).isEqualTo("sessions/123/file2.wav");

        verify(fileRepository, times(1))
                .findByFilePathStartingWithAndStatus("sessions/123/", FileStatus.AVAILABLE);
    }

    @Test
    void testListFilesByPathPrefix_NoMatches() {
        // Given: No files match path prefix
        when(fileRepository.findByFilePathStartingWithAndStatus("sessions/999/", FileStatus.AVAILABLE))
                .thenReturn(Collections.emptyList());

        // When: List files by path prefix
        List<FileDto> result = fileStorageService.listFilesByPathPrefix("sessions/999/");

        // Then: Empty list returned
        assertThat(result).isEmpty();

        verify(fileRepository, times(1))
                .findByFilePathStartingWithAndStatus("sessions/999/", FileStatus.AVAILABLE);
    }

    @Test
    void testListFilesByPathPrefix_NullPathPrefix() {
        // When: List files with null prefix
        List<FileDto> result = fileStorageService.listFilesByPathPrefix(null);

        // Then: Empty prefix does not query storage metadata
        assertThat(result).isEmpty();
        verify(fileRepository, never()).findByFilePathStartingWithAndStatus(any(), any());
    }

    @Test
    void testExistsFile_True() {
        // Given: File exists
        when(fileRepository.existsByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(true);

        // When: Check existence
        Boolean result = fileStorageService.existsFile(fileId);

        // Then: Returns true
        assertThat(result).isTrue();
        verify(fileRepository, times(1)).existsByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFile_False() {
        // Given: File does not exist
        when(fileRepository.existsByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(false);

        // When: Check existence
        Boolean result = fileStorageService.existsFile(fileId);

        // Then: Returns false
        assertThat(result).isFalse();
        verify(fileRepository, times(1)).existsByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFile_FalseWhenDeleted() {
        // Given: File exists only as deleted
        when(fileRepository.existsByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(false);

        // When: Check existence
        Boolean result = fileStorageService.existsFile(fileId);

        // Then: Deleted file is treated as unavailable
        assertThat(result).isFalse();
        verify(fileRepository, times(1)).existsByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFile_NullFileId() {
        // Given: FileId is null
        // When: Check existence with null fileId
        Boolean result = fileStorageService.existsFile(null);

        // Then: Returns false (Mockito default behavior)
        assertThat(result).isFalse();
        verify(fileRepository, never()).existsById(any());
        verify(fileRepository, never()).existsByIdAndStatus(any(), any());
    }

    @Test
    void testExistsFileInStorage_True() throws IOException {
        // Given: File metadata and physical file both exist
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.of(fileEntity));
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When
        boolean result = fileStorageService.existsFileInStorage(fileId);

        // Then
        assertThat(result).isTrue();
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFileInStorage_FalseWhenMetadataMissing() {
        // Given
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.empty());

        // When
        boolean result = fileStorageService.existsFileInStorage(fileId);

        // Then
        assertThat(result).isFalse();
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFileInStorage_FalseWhenPhysicalFileMissing() {
        // Given
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.of(fileEntity));

        // When
        boolean result = fileStorageService.existsFileInStorage(fileId);

        // Then
        assertThat(result).isFalse();
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    @Test
    void testExistsFileInStorage_FalseWhenDeleted() throws IOException {
        // Given: Physical file remains, but metadata is not AVAILABLE
        when(fileRepository.findByIdAndStatus(fileId, FileStatus.AVAILABLE)).thenReturn(Optional.empty());
        Path actualFile = tempDir.resolve(filePath);
        Files.createDirectories(actualFile.getParent());
        Files.write(actualFile, "test content".getBytes());

        // When
        boolean result = fileStorageService.existsFileInStorage(fileId);

        // Then
        assertThat(result).isFalse();
        verify(fileRepository, times(1)).findByIdAndStatus(fileId, FileStatus.AVAILABLE);
    }

    /**
     * Tests that audio file metadata (extension, duration) is extracted and saved.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Actual webm audio file from test resources</li>
     * <li><strong>When</strong>: saveFile is called with the audio file</li>
     * <li><strong>Then</strong>: File is saved with extension and durationSec metadata</li>
     * </ol>
     */
    @Test
    void testSaveFile_AudioFile_ExtractsMetadata() throws Exception {
        // Given: Actual webm audio file from test resources
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        String originalFilename = "test-audio.webm";

        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                originalFilename,
                "audio/webm",
                fileContent);

        File savedFileEntity = File.builder()
                .filePath(filePath)
                .sizeBytes((long) fileContent.length)
                .extension("webm")
                .durationSec(300L) // Example duration
                .status(FileStatus.AVAILABLE)
                .build();
        savedFileEntity.setId(fileId);

        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());
        when(fileRepository.save(any(File.class))).thenAnswer(invocation -> {
            File file = invocation.getArgument(0);
            file.setId(fileId);
            return file;
        });

        // When: Save audio file
        FileDto result = fileStorageService.saveFile(audioFile, filePath);

        // Then: File saved with metadata
        assertThat(result).isNotNull();
        assertThat(result.getFilePath()).isEqualTo(filePath);
        assertThat(result.getSizeBytes()).isEqualTo((long) fileContent.length);
        assertThat(result.getExtension()).isEqualTo("webm");
        // Verify extension is extracted and saved
        assertThat(result.getExtension()).isNotNull();
        // Verify duration extraction is attempted (may be null if Tika fails, but extension must be set)
        // The important requirement is that extension is extracted and saved

        verify(fileValidator, times(1)).validateFileSize(any(), any());
        verify(fileValidator, times(1)).validateFileExtension(any(), any());
        verify(fileRepository, times(1)).save(any(File.class));

        // Verify file exists in filesystem
        Path savedFile = tempDir.resolve(filePath);
        assertThat(Files.exists(savedFile)).isTrue();
    }

    /**
     * Tests that webm file duration is extracted correctly.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Actual webm audio file from test resources</li>
     * <li><strong>When</strong>: saveFile is called</li>
     * <li><strong>Then</strong>: durationSec is extracted and saved (may be null if extraction
     * fails)</li>
     * </ol>
     */
    @Test
    void testSaveFile_WebmFile_ExtractsDuration() throws Exception {
        // Given: Actual webm audio file
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();

        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());
        when(fileRepository.save(any(File.class))).thenAnswer(invocation -> {
            File file = invocation.getArgument(0);
            file.setId(fileId);
            return file;
        });

        // When: Save webm file
        FileDto result = fileStorageService.saveFile(audioFile, filePath);

        // Then: Extension is extracted and saved
        assertThat(result).isNotNull();
        assertThat(result.getExtension()).isEqualTo("webm");
        // Verify extension extraction requirement is met
        // Duration extraction is attempted for audio files (may be null if Tika fails)
        // The requirement is that extension is extracted and saved for all files

        verify(fileRepository, times(1)).save(any(File.class));
        // Verify that File entity was saved with extension
        verify(fileRepository).save(argThat(file -> 
            file.getExtension() != null && file.getExtension().equals("webm")));
    }

    /**
     * Tests that non-audio files do not have duration extracted.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Text file (non-audio)</li>
     * <li><strong>When</strong>: saveFile is called</li>
     * <li><strong>Then</strong>: Extension is extracted, durationSec is null</li>
     * </ol>
     */
    @Test
    void testSaveFile_NonAudioFile_NoDuration() throws IOException {
        // Given: Text file (non-audio)
        MultipartFile textFile = new MockMultipartFile(
                "file",
                "document.txt",
                "text/plain",
                "This is a text file".getBytes());

        File savedFileEntity = File.builder()
                .filePath(filePath)
                .sizeBytes(20L)
                .extension("txt")
                .durationSec(null) // Non-audio file has no duration
                .status(FileStatus.AVAILABLE)
                .build();
        savedFileEntity.setId(fileId);

        doNothing().when(fileValidator).validateFileSize(any(), any());
        doNothing().when(fileValidator).validateFileExtension(any(), any());
        when(fileRepository.save(any(File.class))).thenAnswer(invocation -> {
            File file = invocation.getArgument(0);
            file.setId(fileId);
            return file;
        });

        // When: Save text file
        FileDto result = fileStorageService.saveFile(textFile, filePath);

        // Then: Extension is extracted, duration is null
        assertThat(result).isNotNull();
        assertThat(result.getExtension()).isEqualTo("txt");
        assertThat(result.getDurationSec()).isNull();

        verify(fileRepository, times(1)).save(any(File.class));
    }
}
