package meetings.storage.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class StreamFileStorageServiceImpl implements StreamFileStorageService {

    private static final int WAV_HEADER_SIZE = 44;
    private static final int PCM_SAMPLE_RATE = 16_000;
    private static final short PCM_CHANNELS = 1;
    private static final short PCM_BITS_PER_SAMPLE = 16;

    private final FileLifecycleService fileLifecycleService;
    private final StoragePaths storagePaths;

    @Override
    public File prepareStreamFile(Long sessionId, File existingFile) {
        requireAvailableStreamFile(existingFile);
        File streamFile = existingFile != null ? existingFile : createStreamFile(sessionId);
        Path targetPath = resolveTargetPath(streamFile);

        try {
            Files.createDirectories(targetPath.getParent());
            if (!Files.exists(targetPath) || Files.size(targetPath) < WAV_HEADER_SIZE) {
                writeWaveHeader(targetPath, 0L);
            }
            long sizeBytes = Files.size(targetPath);
            streamFile.setSizeBytes(sizeBytes);
            streamFile.setDurationSec(calculateDurationSeconds(sizeBytes - WAV_HEADER_SIZE));
            streamFile.setStatus(FileStatus.AVAILABLE);
            return fileLifecycleService.saveMetadata(streamFile);
        } catch (IOException e) {
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to prepare appendable recording backup file. sessionId=%s".formatted(sessionId),
                    e);
        }
    }

    @Override
    public File appendPcmChunk(Long sessionId, File existingFile, Long sequence, byte[] pcmChunkBytes) {
        if (sequence == null || sequence < 1) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Recording backup sequence must start from 1.");
        }
        if (pcmChunkBytes == null || pcmChunkBytes.length == 0) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Stream chunk payload is required.");
        }
        if (pcmChunkBytes.length % 2 != 0) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "PCM chunk payload must align to 16-bit samples.");
        }

        File streamFile = prepareStreamFile(sessionId, existingFile);
        Path targetPath = resolveTargetPath(streamFile);

        try {
            if (Files.size(targetPath) <= WAV_HEADER_SIZE && sequence != 1L) {
                throw new ClientException(
                        ErrorCode.BAD_REQUEST,
                        "Recording backup chunk sequence must start from 1. sessionId=%s, actual=%s"
                                .formatted(sessionId, sequence));
            }

            try (RandomAccessFile wavFile = new RandomAccessFile(targetPath.toFile(), "rw")) {
                long dataLength = Math.max(0L, wavFile.length() - WAV_HEADER_SIZE);
                wavFile.seek(wavFile.length());
                wavFile.write(pcmChunkBytes);
                updateWaveHeader(wavFile, dataLength + pcmChunkBytes.length);
            }

            long updatedSize = Files.size(targetPath);
            streamFile.setSizeBytes(updatedSize);
            streamFile.setDurationSec(calculateDurationSeconds(updatedSize - WAV_HEADER_SIZE));
            return fileLifecycleService.saveMetadata(streamFile);
        } catch (IOException e) {
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to append recording backup PCM chunk. sessionId=%s".formatted(sessionId),
                    e);
        }
    }

    @Override
    public File transcodeToWav(Long sessionId, Resource sourceAudio) {
        if (sourceAudio == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Source audio is required.");
        }

        File streamFile = prepareStreamFile(sessionId, null);
        Path targetPath = resolveTargetPath(streamFile);
        Path tempInputPath = null;
        try {
            tempInputPath = Files.createTempFile("recording-backup-source-", ".audio");
            Files.copy(sourceAudio.getInputStream(), tempInputPath, StandardCopyOption.REPLACE_EXISTING);

            Process process = new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-hide_banner",
                    "-loglevel",
                    "error",
                    "-i",
                    tempInputPath.toString(),
                    "-ac",
                    String.valueOf(PCM_CHANNELS),
                    "-ar",
                    String.valueOf(PCM_SAMPLE_RATE),
                    targetPath.toString())
                    .redirectErrorStream(true)
                    .start();
            int exitCode = process.waitFor();
            if (exitCode != 0 || !Files.exists(targetPath) || Files.size(targetPath) <= WAV_HEADER_SIZE) {
                String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                throw new ServerException(
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "Failed to transcode recording backup wav. sessionId=%s, output=%s"
                                .formatted(sessionId, output));
            }

            streamFile.setSizeBytes(Files.size(targetPath));
            streamFile.setDurationSec(calculateDurationSeconds(streamFile.getSizeBytes() - WAV_HEADER_SIZE));
            streamFile.setStatus(FileStatus.AVAILABLE);
            return fileLifecycleService.saveMetadata(streamFile);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Recording backup wav transcode was interrupted. sessionId=%s".formatted(sessionId),
                    e);
        } catch (IOException e) {
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to transcode recording backup wav. sessionId=%s".formatted(sessionId),
                    e);
        } finally {
            if (tempInputPath != null) {
                try {
                    Files.deleteIfExists(tempInputPath);
                } catch (IOException e) {
                    log.debug("Failed to delete temporary backup source file. path={}", tempInputPath, e);
                }
            }
        }
    }

    @Override
    public boolean hasReadableAudio(File streamFile) {
        if (streamFile == null
                || !fileLifecycleService.isAvailable(streamFile)
                || streamFile.getFilePath() == null
                || streamFile.getFilePath().isBlank()) {
            return false;
        }

        Path targetPath = resolveTargetPath(streamFile);
        try {
            return Files.exists(targetPath) && Files.size(targetPath) > WAV_HEADER_SIZE;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public File finalizeFile(File streamFile) {
        if (streamFile == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Stream file is required.");
        }
        requireAvailableStreamFile(streamFile);

        Path targetPath = resolveTargetPath(streamFile);
        try {
            if (!Files.exists(targetPath)) {
                throw new ServerException(
                        ErrorCode.NOT_FOUND,
                        "Recording backup wav source not found in storage. fileId=%s".formatted(streamFile.getId()));
            }

            streamFile.setSizeBytes(Files.size(targetPath));
            streamFile.setDurationSec(calculateDurationSeconds(streamFile.getSizeBytes() - WAV_HEADER_SIZE));
            streamFile.setStatus(FileStatus.AVAILABLE);
            return fileLifecycleService.saveMetadata(streamFile);
        } catch (IOException e) {
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to finalize recording backup file. fileId=%s".formatted(streamFile.getId()),
                    e);
        }
    }

    private File createStreamFile(Long sessionId) {
        String filePath = storagePaths.getSessionStreamBackupPath(sessionId) + "/recording-backup.wav";
        return fileLifecycleService.saveMetadata(File.builder()
                .filePath(filePath)
                .sizeBytes((long) WAV_HEADER_SIZE)
                .extension("wav")
                .durationSec(0L)
                .status(FileStatus.AVAILABLE)
                .build());
    }

    private Path resolveTargetPath(File streamFile) {
        return storagePaths.root().resolve(streamFile.getFilePath());
    }

    private void requireAvailableStreamFile(File streamFile) {
        if (streamFile != null && !fileLifecycleService.isAvailable(streamFile)) {
            throw new ClientException(
                    ErrorCode.NOT_FOUND,
                    "Recording backup file is no longer available. fileId=%s".formatted(streamFile.getId()));
        }
    }

    private void writeWaveHeader(Path targetPath, long dataLength) throws IOException {
        byte[] header = createWaveHeader(dataLength);
        Files.write(targetPath, header);
    }

    private void updateWaveHeader(RandomAccessFile wavFile, long dataLength) throws IOException {
        wavFile.seek(0L);
        wavFile.write(createWaveHeader(dataLength));
    }

    private byte[] createWaveHeader(long dataLength) {
        int blockAlign = PCM_CHANNELS * (PCM_BITS_PER_SAMPLE / 8);
        int byteRate = PCM_SAMPLE_RATE * blockAlign;
        ByteBuffer header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        header.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        header.putInt((int) (36L + dataLength));
        header.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        header.put("fmt ".getBytes(StandardCharsets.US_ASCII));
        header.putInt(16);
        header.putShort((short) 1);
        header.putShort(PCM_CHANNELS);
        header.putInt(PCM_SAMPLE_RATE);
        header.putInt(byteRate);
        header.putShort((short) blockAlign);
        header.putShort(PCM_BITS_PER_SAMPLE);
        header.put("data".getBytes(StandardCharsets.US_ASCII));
        header.putInt((int) dataLength);
        return header.array();
    }

    private long calculateDurationSeconds(long pcmDataLength) {
        if (pcmDataLength <= 0L) {
            return 0L;
        }

        int bytesPerSecond = PCM_SAMPLE_RATE * PCM_CHANNELS * (PCM_BITS_PER_SAMPLE / 8);
        return (long) Math.ceil((double) pcmDataLength / bytesPerSecond);
    }
}
