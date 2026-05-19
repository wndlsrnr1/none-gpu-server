package meetings.storage.util;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * 오디오 파일의 재생 시간을 추출하는 유틸리티 클래스.
 *
 * <p>
 * FFmpeg을 사용하여 오디오 파일을 실제로 디코딩하면서 재생 시간을 추출한다.
 * WebM 등 메타데이터가 없는 파일에서도 정확한 재생 시간을 얻을 수 있다.
 */
@Slf4j
public final class AudioMetadataExtractor {

    private AudioMetadataExtractor() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * 오디오 파일의 재생 시간을 초 단위로 추출한다.
     *
     * <p>
     * FFmpeg의 -progress 옵션을 사용하여 out_time_us 값을 파싱한다.
     * 이 방식은 WebM 파일을 포함한 모든 FFmpeg 지원 포맷에서 작동한다.
     *
     * @param filePath 오디오 파일 경로
     * @return 재생 시간(초), 추출 실패 시 null
     */
    public static Long extractDuration(Path filePath) {
        if (filePath == null) {
            log.warn("File path is null");
            return null;
        }

        if (!Files.exists(filePath)) {
            log.warn("File does not exist: {}", filePath);
            return null;
        }

        Long duration = extractDurationByDecoding(filePath);

        if (duration == null || duration <= 0) {
            log.warn("Could not extract valid duration from file: {}", filePath);
            return null;
        }

        log.debug("Extracted duration {} seconds from file: {}", duration, filePath);
        return duration;
    }

    /**
     * FFmpeg -progress 옵션을 사용하여 재생 시간을 추출한다.
     *
     * <p>
     * out_time_us(마이크로초) 값을 파싱하여 초 단위로 변환한다.
     *
     * @param filePath 오디오 파일 경로
     * @return 재생 시간(초), 실패 시 null
     */
    private static Long extractDurationByDecoding(Path filePath) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "ffmpeg",
                    "-v", "error",
                    "-i", filePath.toAbsolutePath().toString(),
                    "-map", "0:a:0",
                    "-f", "null",
                    "-",
                    "-progress", "pipe:1"
            );

            Process process = processBuilder.start();

            Long lastOutTimeUs = null;

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("out_time_us=")) {
                        String value = line.substring("out_time_us=".length()).trim();
                        try {
                            lastOutTimeUs = Long.parseLong(value);
                        } catch (NumberFormatException e) {
                            log.debug("Failed to parse out_time_us: {}", value);
                        }
                    }
                }
            }

            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("FFmpeg timed out for file: {}", filePath);
                return null;
            }

            if (lastOutTimeUs == null) {
                log.debug("Could not find out_time_us in FFmpeg output for file: {}", filePath);
                return null;
            }

            return (long) Math.ceil(lastOutTimeUs / 1_000_000.0);

        } catch (Exception e) {
            log.debug("Duration extraction failed for file: {}. error={}", filePath, e.getMessage());
            return null;
        }
    }
}
