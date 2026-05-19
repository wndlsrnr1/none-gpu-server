package meetings.storage.service;

import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class FileStorageServicePhysicalCleanupIntegrationTest {

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private FileRepository fileRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockBean
    private StoragePaths storagePaths;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        when(storagePaths.root()).thenReturn(tempDir);
    }

    @Test
    @DisplayName("deleteFile rollback keeps metadata and physical content available")
    void deleteFile_rollbackKeepsMetadataAndPhysicalContentAvailable() throws IOException {
        File file = saveAvailableFile("sessions/physical-cleanup/rollback.wav");
        Path physicalFile = writePhysicalFile(file.getFilePath());

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.executeWithoutResult(status -> {
            fileStorageService.deleteFile(file.getId());
            status.setRollbackOnly();
        });

        File restoredFile = fileRepository.findById(file.getId()).orElseThrow();
        assertThat(restoredFile.getStatus()).isEqualTo(FileStatus.AVAILABLE);
        assertThat(restoredFile.getDeletedAt()).isNull();
        assertThat(restoredFile.getPhysicalDeletedAt()).isNull();
        assertThat(physicalFile).exists();
    }

    @Test
    @DisplayName("deleteFile commit marks deleted and physical cleanup complete")
    void deleteFile_commitMarksDeletedAndPhysicalCleanupComplete() throws IOException {
        File file = saveAvailableFile("sessions/physical-cleanup/commit.wav");
        Path physicalFile = writePhysicalFile(file.getFilePath());

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.executeWithoutResult(status -> fileStorageService.deleteFile(file.getId()));

        File deletedFile = fileRepository.findById(file.getId()).orElseThrow();
        assertThat(deletedFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(deletedFile.getDeletedAt()).isNotNull();
        assertThat(deletedFile.getPhysicalDeletedAt()).isNotNull();
        assertThat(physicalFile).doesNotExist();
    }

    private File saveAvailableFile(String filePath) {
        return fileRepository.save(File.builder()
                .filePath(filePath)
                .sizeBytes(10L)
                .extension("wav")
                .build());
    }

    private Path writePhysicalFile(String filePath) throws IOException {
        Path physicalFile = tempDir.resolve(filePath);
        Files.createDirectories(physicalFile.getParent());
        Files.writeString(physicalFile, "content");
        return physicalFile;
    }
}
