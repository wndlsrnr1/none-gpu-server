package meetings.storage.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { StreamFileStorageServiceImpl.class })
class StreamFileStorageServiceTest {

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @MockBean
    private StoragePaths storagePaths;

    @Autowired
    private StreamFileStorageService streamFileStorageService;

    @TempDir
    Path tempDir;

    private File initialFile;

    @BeforeEach
    void setUp() {
        when(storagePaths.root()).thenReturn(tempDir);
        when(storagePaths.getSessionStreamBackupPath(1L)).thenReturn("sessions/1/recording-backup");
        initialFile = File.builder()
                .filePath("sessions/1/recording-backup/recording-backup.wav")
                .sizeBytes(44L)
                .extension("wav")
                .status(FileStatus.AVAILABLE)
                .build();
        initialFile.setId(10L);

        when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
        when(fileLifecycleService.saveMetadata(any(File.class))).thenAnswer(invocation -> {
            File saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(10L);
            }
            return saved;
        });
    }

    @Test
    void prepareStreamFile_CreatesWavHeaderImmediately() throws Exception {
        File saved = streamFileStorageService.prepareStreamFile(1L, null);
        Path sourcePath = tempDir.resolve("sessions/1/recording-backup/recording-backup.wav");
        byte[] header = Files.readAllBytes(sourcePath);

        assertThat(saved.getFilePath()).isEqualTo("sessions/1/recording-backup/recording-backup.wav");
        assertThat(saved.getSizeBytes()).isEqualTo(44L);
        assertThat(new String(header, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(header, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WAVE");
    }

    @Test
    void appendPcmChunk_AppendsDataIntoSingleWavFile() throws Exception {
        streamFileStorageService.prepareStreamFile(1L, initialFile);
        byte[] firstChunk = createPcmChunk(1600);
        byte[] secondChunk = createPcmChunk(800);

        streamFileStorageService.appendPcmChunk(1L, initialFile, 1L, firstChunk);
        File saved = streamFileStorageService.appendPcmChunk(1L, initialFile, 2L, secondChunk);

        Path sourcePath = tempDir.resolve("sessions/1/recording-backup/recording-backup.wav");
        byte[] content = Files.readAllBytes(sourcePath);
        ByteBuffer header = ByteBuffer.wrap(content).order(ByteOrder.LITTLE_ENDIAN);

        assertThat(saved.getSizeBytes()).isEqualTo(44L + firstChunk.length + secondChunk.length);
        assertThat(header.getInt(4)).isEqualTo(36 + firstChunk.length + secondChunk.length);
        assertThat(header.getInt(40)).isEqualTo(firstChunk.length + secondChunk.length);
        assertThat(streamFileStorageService.hasReadableAudio(saved)).isTrue();
    }

    @Test
    void appendPcmChunk_FirstSequenceMustStartFromOne() {
        ClientException exception = assertThrows(
                ClientException.class,
                () -> streamFileStorageService.appendPcmChunk(1L, initialFile, 2L, createPcmChunk(100)));

        assertThat(exception.getMessage()).contains("must start from 1");
    }

    @Test
    void prepareStreamFile_rejectsDeletedExistingFile() {
        File deletedFile = deletedStreamFile();

        ClientException exception = assertThrows(
                ClientException.class,
                () -> streamFileStorageService.prepareStreamFile(1L, deletedFile));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedFile.getStatus()).isEqualTo(FileStatus.DELETED);
        verify(fileLifecycleService, never()).saveMetadata(deletedFile);
    }

    @Test
    void appendPcmChunk_rejectsDeletedExistingFile() throws Exception {
        File deletedFile = deletedStreamFile();
        Path sourcePath = tempDir.resolve(deletedFile.getFilePath());
        Files.createDirectories(sourcePath.getParent());
        writeReadableWav();
        long originalSize = Files.size(sourcePath);

        ClientException exception = assertThrows(
                ClientException.class,
                () -> streamFileStorageService.appendPcmChunk(1L, deletedFile, 1L, createPcmChunk(100)));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(Files.size(sourcePath)).isEqualTo(originalSize);
        verify(fileLifecycleService, never()).saveMetadata(deletedFile);
    }

    @Test
    void finalizeFile_rejectsDeletedStreamFile() throws Exception {
        File deletedFile = deletedStreamFile();
        Path sourcePath = tempDir.resolve(deletedFile.getFilePath());
        Files.createDirectories(sourcePath.getParent());
        writeReadableWav();

        ClientException exception = assertThrows(
                ClientException.class,
                () -> streamFileStorageService.finalizeFile(deletedFile));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedFile.getStatus()).isEqualTo(FileStatus.DELETED);
        verify(fileLifecycleService, never()).saveMetadata(deletedFile);
    }

    @Test
    void hasReadableAudio_returnsFalseForDeletedFile() throws Exception {
        File deletedFile = deletedStreamFile();
        Path sourcePath = tempDir.resolve(deletedFile.getFilePath());
        Files.createDirectories(sourcePath.getParent());
        writeReadableWav();

        assertThat(streamFileStorageService.hasReadableAudio(deletedFile)).isFalse();
    }

    @Test
    void transcodeToWav_CreatesSingleReadableSource() throws Exception {
        Assumptions.assumeTrue(isFfmpegAvailable(), "ffmpeg is required for transcoding test");

        ClassPathResource sourceAudio = new ClassPathResource("audio/test-audio.webm");
        File transcoded = streamFileStorageService.transcodeToWav(1L, sourceAudio);
        Path finalPath = tempDir.resolve(transcoded.getFilePath());

        assertThat(Files.exists(finalPath)).isTrue();
        assertThat(transcoded.getExtension()).isEqualTo("wav");
        assertThat(transcoded.getSizeBytes()).isGreaterThan(44L);
        assertThat(streamFileStorageService.hasReadableAudio(transcoded)).isTrue();
    }

    private boolean isFfmpegAvailable() {
        try {
            Process process = new ProcessBuilder("ffmpeg", "-version").start();
            return process.waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Test
    void finalizeFile_PreservesExistingReadableWavSource() throws Exception {
        streamFileStorageService.prepareStreamFile(1L, initialFile);
        streamFileStorageService.appendPcmChunk(1L, initialFile, 1L, createPcmChunk(1600));
        File finalized = streamFileStorageService.finalizeFile(initialFile);

        Path finalPath = tempDir.resolve(initialFile.getFilePath());
        assertThat(Files.exists(finalPath)).isTrue();
        assertThat(finalized.getSizeBytes()).isGreaterThan(44L);
        assertThat(finalized.getDurationSec()).isNotNull();
    }

    private byte[] createPcmChunk(int sampleCount) {
        ByteBuffer buffer = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < sampleCount; i++) {
            buffer.putShort((short) (i % 1024));
        }
        return buffer.array();
    }

    private File deletedStreamFile() {
        File deletedFile = File.builder()
                .filePath("sessions/1/recording-backup/recording-backup.wav")
                .sizeBytes(44L)
                .extension("wav")
                .status(FileStatus.DELETED)
                .build();
        deletedFile.setId(20L);
        return deletedFile;
    }

    private void writeReadableWav() throws Exception {
        streamFileStorageService.prepareStreamFile(1L, initialFile);
        streamFileStorageService.appendPcmChunk(1L, initialFile, 1L, createPcmChunk(100));
    }
}
