package meetings.e2e.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

public final class LiveSecretLoader {

    private static final Path DEFAULT_SECRET_PATH = Path.of("secrets", "stt-live.env");

    private final Path secretFilePath;
    private final Map<String, String> environment;
    private final Map<String, String> systemProperties;

    public LiveSecretLoader(Path secretFilePath, Map<String, String> environment, Map<String, String> systemProperties) {
        this.secretFilePath = secretFilePath;
        this.environment = environment;
        this.systemProperties = systemProperties;
    }

    public static LiveSecretLoader forDefaultPath() {
        return new LiveSecretLoader(DEFAULT_SECRET_PATH, System.getenv(), systemPropertiesAsMap());
    }

    public Optional<String> load(String key) {
        Optional<String> fromEnvironment = nonBlank(environment.get(key));
        if (fromEnvironment.isPresent()) {
            return fromEnvironment;
        }

        Optional<String> fromSystemProperties = nonBlank(systemProperties.get(key));
        if (fromSystemProperties.isPresent()) {
            return fromSystemProperties;
        }

        Map<String, String> fileValues = readEnvFile();
        return nonBlank(fileValues.get(key));
    }

    public Path getSecretFilePath() {
        return secretFilePath;
    }

    private Map<String, String> readEnvFile() {
        if (!Files.exists(secretFilePath)) {
            return Map.of();
        }

        try {
            Map<String, String> parsed = new HashMap<>();
            for (String rawLine : Files.readAllLines(secretFilePath)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                String normalized = line.startsWith("export ") ? line.substring("export ".length()).trim() : line;
                int separatorIndex = normalized.indexOf('=');
                if (separatorIndex <= 0) {
                    continue;
                }

                String key = normalized.substring(0, separatorIndex).trim();
                String value = normalized.substring(separatorIndex + 1).trim();
                parsed.put(key, stripWrappingQuotes(value));
            }
            return parsed;
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read live secret file at runtime.", exception);
        }
    }

    private static Optional<String> nonBlank(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(trimmed);
    }

    private static String stripWrappingQuotes(String value) {
        if (value.length() < 2) {
            return value;
        }
        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static Map<String, String> systemPropertiesAsMap() {
        Properties properties = System.getProperties();
        Map<String, String> mapped = new HashMap<>();
        for (String propertyName : properties.stringPropertyNames()) {
            mapped.put(propertyName, properties.getProperty(propertyName));
        }
        return mapped;
    }
}
