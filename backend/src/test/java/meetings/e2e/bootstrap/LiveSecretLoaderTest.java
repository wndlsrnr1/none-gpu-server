package meetings.e2e.bootstrap;

import meetings.e2e.support.LiveSecretLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LiveSecretLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Loader returns empty when no env, no system property, and no secret file")
    void shouldReturnEmptyWhenNoSecretSourceExists() {
        Path missingPath = tempDir.resolve("missing.env");

        LiveSecretLoader loader = new LiveSecretLoader(
                missingPath,
                Map.of(),
                Map.of()
        );

        Optional<String> loaded = loader.load("STT_LIVE_API_KEY");

        assertThat(loaded).isEmpty();
    }

    @Test
    @DisplayName("Loader prefers environment variable over file value")
    void shouldPreferEnvironmentValueOverFile() throws IOException {
        Path secretFile = tempDir.resolve("stt-live.env");
        Files.writeString(secretFile, "STT_LIVE_API_KEY=file-value\n");

        LiveSecretLoader loader = new LiveSecretLoader(
                secretFile,
                Map.of("STT_LIVE_API_KEY", "env-value"),
                Map.of()
        );

        Optional<String> loaded = loader.load("STT_LIVE_API_KEY");

        assertThat(loaded).contains("env-value");
    }

    @Test
    @DisplayName("Loader can read secret from gitignored env file")
    void shouldLoadSecretFromEnvFile() throws IOException {
        Path secretFile = tempDir.resolve("stt-live.env");
        Files.writeString(secretFile, "STT_LIVE_API_KEY=file-only-value\nANOTHER=value\n");

        LiveSecretLoader loader = new LiveSecretLoader(
                secretFile,
                Map.of(),
                Map.of()
        );

        Optional<String> loaded = loader.load("STT_LIVE_API_KEY");

        assertThat(loaded).contains("file-only-value");
    }
}
