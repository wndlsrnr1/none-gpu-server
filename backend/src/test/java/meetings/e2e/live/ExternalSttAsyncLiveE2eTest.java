package meetings.e2e.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.e2e.support.BoundedPolling;
import meetings.e2e.support.LiveSecretLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ExternalSttAsyncLiveE2eTest {

    private static final String LIVE_FLAG_PROPERTY = "stt.live.enabled";
    private static final String LIVE_FLAG_ENV_KEY = "STT_LIVE_ENABLED";
    private static final String BASE_URL_KEY = "STT_LIVE_BASE_URL";
    private static final String API_KEY_KEY = "STT_LIVE_API_KEY";
    private static final String AUDIO_FILE_KEY = "STT_LIVE_AUDIO_FILE";
    private static final Path DEFAULT_AUDIO_FILE = Path.of("src", "test", "resources", "audio", "test-audio.webm");
    private static final Duration POLL_TIMEOUT = Duration.ofMinutes(8);
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(5);

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Live STT async submit + poll reaches completed terminal status with structural result assertions")
    void shouldSubmitAndPollToCompletedWithStructuralAssertionsWhenValidApiKeyConfigured() {
        LiveRuntimeConfig runtimeConfig = requireRuntimeConfig(true);

        JsonNode submitResponse = submitAsync(runtimeConfig.baseApiUrl(), runtimeConfig.apiKey(), runtimeConfig.audioFilePath());
        String jobId = requireText(submitResponse, "job_id", "submit response");
        requireText(submitResponse, "status", "submit response");

        JsonNode terminalPollResponse = BoundedPolling.poll(
                "live async STT job reaches terminal status. jobId=" + jobId,
                POLL_TIMEOUT,
                POLL_INTERVAL,
                () -> pollAsync(runtimeConfig.baseApiUrl(), runtimeConfig.apiKey(), jobId),
                this::isTerminalStatus
        );

        String terminalStatus = requireText(terminalPollResponse, "status", "poll response").toLowerCase(Locale.ROOT);
        assertThat(terminalStatus)
                .as("Expected terminal status to be completed or failed")
                .isIn("completed", "failed");
        assertThat(terminalStatus)
                .as("Valid-key live flow must complete successfully")
                .isEqualTo("completed");

        assertResultStructure(terminalPollResponse);
    }

    @Test
    @DisplayName("Live STT async submit returns non-2xx on invalid API key")
    void shouldReturnNon2xxWhenInvalidApiKeyIsUsed() {
        LiveRuntimeConfig runtimeConfig = requireRuntimeConfig(false);
        String invalidApiKey = "invalid-live-key-for-auth-edge";

        assertThatThrownBy(() -> submitAsync(runtimeConfig.baseApiUrl(), invalidApiKey, runtimeConfig.audioFilePath()))
                .isInstanceOf(HttpStatusCodeException.class)
                .satisfies(throwable -> {
                    HttpStatusCodeException exception = (HttpStatusCodeException) throwable;
                    assertThat(exception.getStatusCode().is2xxSuccessful())
                            .as("Invalid API key must not produce 2xx")
                            .isFalse();
                });
    }

    private LiveRuntimeConfig requireRuntimeConfig(boolean requireApiKey) {
        LiveSecretLoader secretLoader = LiveSecretLoader.forDefaultPath();

        boolean enabledByProperty = isEnabledFlag(System.getProperty(LIVE_FLAG_PROPERTY));
        boolean enabledByEnv = secretLoader.load(LIVE_FLAG_ENV_KEY)
                .map(this::isEnabledFlag)
                .orElse(false);
        assumeTrue(enabledByProperty || enabledByEnv,
                () -> "Skipped live STT async E2E: set -Dstt.live.enabled=true or STT_LIVE_ENABLED=true.");

        Optional<String> baseUrl = secretLoader.load(BASE_URL_KEY);
        assumeTrue(baseUrl.isPresent(),
                () -> "Skipped live STT async E2E: missing STT_LIVE_BASE_URL (env -> JVM property -> secrets/stt-live.env).");

        Path audioFilePath = resolveAudioFilePath(secretLoader);
        assumeTrue(Files.exists(audioFilePath),
                () -> "Skipped live STT async E2E: audio file not found at " + audioFilePath
                        + " (set STT_LIVE_AUDIO_FILE to override).");

        Optional<String> apiKey = secretLoader.load(API_KEY_KEY);
        if (requireApiKey) {
            assumeTrue(apiKey.isPresent(),
                    () -> "Skipped live STT async E2E: missing STT_LIVE_API_KEY (env -> JVM property -> secrets/stt-live.env).");
        }

        return new LiveRuntimeConfig(
                normalizeApiBaseUrl(baseUrl.get()),
                apiKey.orElse(""),
                audioFilePath
        );
    }

    private Path resolveAudioFilePath(LiveSecretLoader secretLoader) {
        Optional<String> configuredPath = secretLoader.load(AUDIO_FILE_KEY);
        if (configuredPath.isPresent()) {
            return Path.of(configuredPath.get()).toAbsolutePath().normalize();
        }
        return DEFAULT_AUDIO_FILE.toAbsolutePath().normalize();
    }

    private String normalizeApiBaseUrl(String configuredBaseUrl) {
        String normalized = configuredBaseUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.endsWith("/ai/api/v1")) {
            return normalized;
        }
        return normalized + "/ai/api/v1";
    }

    private JsonNode submitAsync(String baseApiUrl, String apiKey, Path audioFilePath) {
        URI submitUri = UriComponentsBuilder.fromUriString(baseApiUrl + "/stt/async/file")
                .queryParam("language", "ko")
                .queryParam("enable_diarization", true)
                .queryParam("enable_summary", false)
                .queryParam("model_size", "large-v2")
                .queryParam("summary_model", "")
                .queryParam("whisper_backend", "faster-whisper")
                .build(true)
                .toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(apiKey);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("audio_file", new FileSystemResource(audioFilePath));

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(submitUri, HttpMethod.POST, requestEntity, String.class);
        return parseJson(response.getBody(), "submit response");
    }

    private JsonNode pollAsync(String baseApiUrl, String apiKey, String jobId) {
        URI pollUri = UriComponentsBuilder.fromUriString(baseApiUrl + "/stt/async/{jobId}")
                .buildAndExpand(jobId)
                .toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<String> response = restTemplate.exchange(pollUri, HttpMethod.GET, requestEntity, String.class);
        return parseJson(response.getBody(), "poll response");
    }

    private JsonNode parseJson(String body, String sourceLabel) {
        assertThat(body)
                .as("Expected non-empty body from %s", sourceLabel)
                .isNotBlank();
        try {
            return objectMapper.readTree(body);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse " + sourceLabel + " as JSON.", exception);
        }
    }

    private boolean isTerminalStatus(JsonNode pollResponse) {
        JsonNode statusNode = pollResponse.path("status");
        if (!statusNode.isTextual()) {
            return false;
        }
        String status = statusNode.asText().toLowerCase(Locale.ROOT);
        return "completed".equals(status) || "failed".equals(status);
    }

    private String requireText(JsonNode node, String fieldName, String sourceLabel) {
        JsonNode valueNode = node.path(fieldName);
        assertThat(valueNode.isTextual())
                .as("Expected `%s` to be a text field in %s", fieldName, sourceLabel)
                .isTrue();
        String value = valueNode.asText();
        assertThat(value)
                .as("Expected `%s` to be non-blank in %s", fieldName, sourceLabel)
                .isNotBlank();
        return value;
    }

    private void assertResultStructure(JsonNode pollResponse) {
        JsonNode resultNode = pollResponse.path("result");
        assertThat(resultNode.isObject())
                .as("Expected poll result object")
                .isTrue();

        JsonNode transcriptsNode = resultNode.path("transcripts");
        assertThat(transcriptsNode.isObject())
                .as("Expected transcripts object")
                .isTrue();
        assertThat(transcriptsNode.path("text").asText())
                .as("Expected transcript text")
                .isNotBlank();

        JsonNode segmentsNode = transcriptsNode.path("segments");
        assertThat(segmentsNode.isArray())
                .as("Expected segments array")
                .isTrue();
        assertThat(segmentsNode.size())
                .as("Expected at least one segment")
                .isGreaterThan(0);

        JsonNode firstSegment = segmentsNode.get(0);
        assertThat(firstSegment.path("text").asText())
                .as("Expected segment text")
                .isNotBlank();
        assertThat(firstSegment.path("start").isNumber())
                .as("Expected segment start to be numeric")
                .isTrue();
        assertThat(firstSegment.path("end").isNumber())
                .as("Expected segment end to be numeric")
                .isTrue();

        JsonNode speakersNode = transcriptsNode.path("speakers");
        assertThat(speakersNode.isArray())
                .as("Expected speakers array")
                .isTrue();
        assertThat(speakersNode.size())
                .as("Expected at least one speaker")
                .isGreaterThan(0);

        JsonNode firstSpeaker = speakersNode.get(0);
        assertThat(firstSpeaker.path("speaker_id").asText())
                .as("Expected speaker_id")
                .isNotBlank();
    }

    private boolean isEnabledFlag(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return "true".equals(normalized)
                || "1".equals(normalized)
                || "yes".equals(normalized)
                || "y".equals(normalized);
    }

    private record LiveRuntimeConfig(String baseApiUrl, String apiKey, Path audioFilePath) {
    }
}
