package meetings.storage.service;

import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StreamFileStorageServiceImplTest {

    @TempDir
    private Path tempDir;

    @Mock
    private FileLifecycleService fileLifecycleService;

    private StreamFileStorageServiceImpl streamFileStorageService;

    @BeforeEach
    void setUp() {
        AtomicLong idSequence = new AtomicLong(1L);
        when(fileLifecycleService.isAvailable(any(File.class))).thenReturn(true);
        when(fileLifecycleService.saveMetadata(any(File.class))).thenAnswer(invocation -> {
            File file = invocation.getArgument(0);
            if (file.getId() == null) {
                file.setId(idSequence.getAndIncrement());
            }
            return file;
        });

        streamFileStorageService = new StreamFileStorageServiceImpl(
                fileLifecycleService,
                new StoragePaths(tempDir));
    }

    @Test
    @DisplayName("prepareStreamFile은 세그먼트 없이 append 가능한 wav source 파일을 즉시 만든다")
    void prepareStreamFile_createsAppendableWavSourceImmediately() throws Exception {
        File streamFile = streamFileStorageService.prepareStreamFile(77L, null);

        Path sourcePath = tempDir.resolve(streamFile.getFilePath());

        assertThat(streamFile.getExtension()).isEqualTo("wav");
        assertThat(sourcePath).exists();
        assertThat(Files.size(sourcePath)).isEqualTo(44L);
        assertThat(Files.exists(sourcePath.getParent().resolve("segments"))).isFalse();
        assertThat(streamFileStorageService.hasReadableAudio(streamFile)).isFalse();
    }

    @Test
    @DisplayName("appendPcmChunk은 동일 wav 파일에 데이터를 누적하고 항상 읽을 수 있는 header를 유지한다")
    void appendPcmChunk_appendsIntoSingleReadableWavFile() throws Exception {
        File preparedFile = streamFileStorageService.prepareStreamFile(78L, null);
        byte[] firstChunk = createPcmChunk(1600);
        byte[] secondChunk = createPcmChunk(800);

        File firstAppendResult = streamFileStorageService.appendPcmChunk(78L, preparedFile, 1L, firstChunk);
        File secondAppendResult = streamFileStorageService.appendPcmChunk(78L, firstAppendResult, 2L, secondChunk);
        Path sourcePath = tempDir.resolve(secondAppendResult.getFilePath());
        byte[] content = Files.readAllBytes(sourcePath);
        ByteBuffer header = ByteBuffer.wrap(content).order(ByteOrder.LITTLE_ENDIAN);

        assertThat(sourcePath).exists();
        assertThat(new String(content, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(content, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WAVE");
        assertThat(header.getInt(4)).isEqualTo(36 + firstChunk.length + secondChunk.length);
        assertThat(header.getInt(40)).isEqualTo(firstChunk.length + secondChunk.length);
        assertThat(content.length).isEqualTo(44 + firstChunk.length + secondChunk.length);
        assertThat(secondAppendResult.getSizeBytes()).isEqualTo((long) content.length);
        assertThat(secondAppendResult.getDurationSec()).isEqualTo(1L);
        assertThat(streamFileStorageService.hasReadableAudio(secondAppendResult)).isTrue();
    }

    private byte[] createPcmChunk(int sampleCount) {
        ByteBuffer buffer = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < sampleCount; i++) {
            buffer.putShort((short) (i % 2048));
        }
        return buffer.array();
    }
}
