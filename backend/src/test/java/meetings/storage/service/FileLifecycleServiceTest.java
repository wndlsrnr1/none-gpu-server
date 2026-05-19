package meetings.storage.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.model.FileDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { FileLifecycleServiceImpl.class })
class FileLifecycleServiceTest {

    @MockBean
    private FileRepository fileRepository;

    @jakarta.annotation.Resource
    private FileLifecycleService fileLifecycleService;

    private File availableFile;
    private File deletedFile;

    @BeforeEach
    void setUp() {
        availableFile = file(1L, FileStatus.AVAILABLE, 100L);
        deletedFile = file(2L, FileStatus.DELETED, 200L);
    }

    @Test
    void requireAvailableFile_returnsAvailableFileOnly() {
        when(fileRepository.findByIdAndStatus(1L, FileStatus.AVAILABLE)).thenReturn(Optional.of(availableFile));

        File result = fileLifecycleService.requireAvailableFile(1L, "Logo file");

        assertThat(result).isSameAs(availableFile);
    }

    @Test
    void requireAvailableFile_throwsNotFoundForDeletedOrMissingFile() {
        when(fileRepository.findByIdAndStatus(2L, FileStatus.AVAILABLE)).thenReturn(Optional.empty());

        ClientException exception = assertThrows(
                ClientException.class,
                () -> fileLifecycleService.requireAvailableFile(2L, "Logo file"));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void isAvailable_returnsFalseForNullOrDeletedFile() {
        assertThat(fileLifecycleService.isAvailable(null)).isFalse();
        assertThat(fileLifecycleService.isAvailable(deletedFile)).isFalse();
        assertThat(fileLifecycleService.isAvailable(availableFile)).isTrue();
    }

    @Test
    void toAvailableDto_hidesDeletedFile() {
        ClientException exception = assertThrows(
                ClientException.class,
                () -> fileLifecycleService.toAvailableDto(deletedFile, "Audio file"));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void updateDuration_updatesAvailableFileOnly() {
        fileLifecycleService.updateDuration(availableFile, 30L);

        assertThat(availableFile.getDurationSec()).isEqualTo(30L);
        verify(fileRepository).save(availableFile);
    }

    @Test
    void updateDuration_doesNotSaveDeletedFile() {
        fileLifecycleService.updateDuration(deletedFile, 30L);

        assertThat(deletedFile.getDurationSec()).isNull();
        verify(fileRepository, never()).save(deletedFile);
    }

    @Test
    void getSessionArtifactStorageBytes_delegatesStorageAggregate() {
        when(fileRepository.sumSizeBytesByCompanyId(10L)).thenReturn(600L);

        long result = fileLifecycleService.getSessionArtifactStorageBytes(10L);

        assertThat(result).isEqualTo(600L);
    }

    private File file(Long id, FileStatus status, Long sizeBytes) {
        File file = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(id))
                .sizeBytes(sizeBytes)
                .extension("wav")
                .status(status)
                .build();
        file.setId(id);
        return file;
    }
}
