package meetings.storage.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test class for validating audio metadata extraction functionality of AudioMetadataExtractor.
 *
 * <p>
 * This test class contains integration tests for the AudioMetadataExtractor utility class.
 * It tests the FFmpeg-based duration extraction from various audio file formats.
 *
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real audio files from test resources to verify actual FFmpeg integration</li>
 * <li>Uses temporary files for edge case testing (non-audio files, etc.)</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and error cases</li>
 * </ul>
 *
 * <p>
 * Test environment:
 * <ul>
 * <li>Requires FFmpeg to be installed and available in system PATH</li>
 * <li>Uses test audio files from src/test/resources/audio/</li>
 * <li>Uses JUnit 5 @TempDir for temporary file creation</li>
 * </ul>
 *
 * <p>
 * Environment Requirements:
 * <ul>
 * <li>FFmpeg must be installed (tested with version 4.4.2)</li>
 * <li>FFmpeg must be available in system PATH</li>
 * </ul>
 */
class AudioMetadataExtractorTest {

    /** Temporary directory for creating test files. */
    @TempDir
    Path tempDir;

    /** Path to the test WebM audio file (5 minutes duration). */
    private Path testWebmFile;

    /** Expected duration of the test WebM file in seconds (5 minutes = 300 seconds). */
    private static final Long EXPECTED_WEBM_DURATION = 300L;

    /** Tolerance for duration comparison in seconds (allows ±1 second difference). */
    private static final Long DURATION_TOLERANCE = 1L;

    @BeforeEach
    void setUp() throws Exception {
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        testWebmFile = Paths.get(resource.getURI());
    }

    /**
     * Tests successful duration extraction from a valid WebM audio file.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: A valid WebM audio file exists in test resources (5 minutes duration)</li>
     * <li><strong>When</strong>: extractDuration is called with the file path</li>
     * <li><strong>Then</strong>: Returns the duration in seconds (300) within tolerance (±1 second)</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned duration is not null</li>
     * <li>Returned duration is approximately 300 seconds (within ±1 second tolerance)</li>
     * <li>FFmpeg successfully parses the Duration line from output</li>
     * </ul>
     */
    @Test
    @DisplayName("extractDuration: Should extract duration from valid WebM file")
    void extractDuration_success_webmFile() {
        // Given: Valid WebM audio file exists (5 minutes = 300 seconds)

        // When: Extract duration from WebM file
        Long duration = AudioMetadataExtractor.extractDuration(testWebmFile);

        // Then: Duration is extracted correctly (300 seconds ± 1 second)
        assertThat(duration)
                .as("Duration should not be null for valid WebM file")
                .isNotNull();
        assertThat(duration)
                .as("Duration should be approximately 300 seconds (5 minutes) within tolerance")
                .isBetween(EXPECTED_WEBM_DURATION - DURATION_TOLERANCE, EXPECTED_WEBM_DURATION + DURATION_TOLERANCE);
    }

    /**
     * Tests that null path returns null.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Null file path</li>
     * <li><strong>When</strong>: extractDuration is called with null</li>
     * <li><strong>Then</strong>: Returns null without throwing exception</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    @DisplayName("extractDuration: Should return null for null path")
    void extractDuration_nullPath() {
        // Given: Null file path

        // When: Extract duration from null path
        Long duration = AudioMetadataExtractor.extractDuration(null);

        // Then: Returns null
        assertThat(duration)
                .as("Duration should be null for null path")
                .isNull();
    }

    /**
     * Tests that non-existent file returns null.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: A file path that does not exist</li>
     * <li><strong>When</strong>: extractDuration is called with the non-existent path</li>
     * <li><strong>Then</strong>: Returns null without throwing exception</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    @DisplayName("extractDuration: Should return null for non-existent file")
    void extractDuration_nonExistentFile() {
        // Given: Non-existent file path
        Path nonExistentFile = tempDir.resolve("non-existent-file.webm");

        // When: Extract duration from non-existent file
        Long duration = AudioMetadataExtractor.extractDuration(nonExistentFile);

        // Then: Returns null
        assertThat(duration)
                .as("Duration should be null for non-existent file")
                .isNull();
    }

    /**
     * Tests that invalid file format returns null.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: A text file (not an audio file) exists</li>
     * <li><strong>When</strong>: extractDuration is called with the text file path</li>
     * <li><strong>Then</strong>: Returns null as FFmpeg cannot extract duration</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    @DisplayName("extractDuration: Should return null for non-audio file")
    void extractDuration_invalidFormat() throws IOException {
        // Given: Create a text file (not an audio file)
        Path textFile = tempDir.resolve("test-file.txt");
        Files.writeString(textFile, "This is not an audio file");

        // When: Extract duration from text file
        Long duration = AudioMetadataExtractor.extractDuration(textFile);

        // Then: Returns null (FFmpeg cannot extract duration from non-audio)
        assertThat(duration)
                .as("Duration should be null for non-audio file")
                .isNull();
    }

    /**
     * Tests successful duration extraction with absolute path.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: A valid WebM file with absolute path</li>
     * <li><strong>When</strong>: extractDuration is called with absolute path</li>
     * <li><strong>Then</strong>: Returns the correct duration</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned duration is not null</li>
     * <li>Returned duration is approximately 300 seconds</li>
     * </ul>
     */
    @Test
    @DisplayName("extractDuration: Should work with absolute path")
    void extractDuration_success_absolutePath() {
        // Given: Valid WebM file with absolute path
        Path absolutePath = testWebmFile.toAbsolutePath();

        // When: Extract duration using absolute path
        Long duration = AudioMetadataExtractor.extractDuration(absolutePath);

        // Then: Duration is extracted correctly
        assertThat(duration)
                .as("Duration should not be null for absolute path")
                .isNotNull();
        assertThat(duration)
                .as("Duration should be approximately 300 seconds")
                .isBetween(EXPECTED_WEBM_DURATION - DURATION_TOLERANCE, EXPECTED_WEBM_DURATION + DURATION_TOLERANCE);
    }

}
