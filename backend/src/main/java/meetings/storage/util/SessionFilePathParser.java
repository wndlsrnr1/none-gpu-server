package meetings.storage.util;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for parsing session file paths.
 * 
 * <p>
 * This class provides pure functions for extracting information from file paths
 * that follow the session file pattern: "sessions/{sessionId}/audio.{ext}".
 * 
 * <p>
 * Following Effective Java Item 4 principle, this is a utility class that cannot
 * be instantiated. All methods are static.
 * 
 * <p>
 * File path format:
 * <ul>
 * <li>Session files: "sessions/{sessionId}/audio.{ext}"</li>
 * <li>Example: "sessions/123/audio.wav"</li>
 * </ul>
 */
public final class SessionFilePathParser {

    /**
     * Private constructor to prevent instantiation.
     */
    private SessionFilePathParser() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Pattern to extract sessionId from filePath: "sessions/{sessionId}/audio.{ext}".
     * 
     * <p>
     * This pattern matches file paths that start with "sessions/" followed by
     * a numeric session ID and a forward slash.
     */
    private static final Pattern SESSION_PATH_PATTERN = Pattern.compile("^sessions/(\\d+)/");

    /**
     * Checks if a file path matches the session file pattern.
     * 
     * <p>
     * This method checks if the file path starts with "sessions/{sessionId}/"
     * where sessionId is a numeric value.
     * 
     * @param filePath File path to check (may be null)
     * @return true if the file path matches the session file pattern, false otherwise
     */
    public static boolean isSessionFile(String filePath) {
        if (filePath == null) {
            return false;
        }
        return SESSION_PATH_PATTERN.matcher(filePath).find();
    }

    /**
     * Extracts session ID from a session file path.
     * 
     * <p>
     * This method extracts the session ID from file paths in the format
     * "sessions/{sessionId}/audio.{ext}".
     * 
     * <p>
     * Returns empty Optional if:
     * <ul>
     * <li>File path is null</li>
     * <li>File path doesn't match the session file pattern</li>
     * <li>Session ID cannot be parsed as a Long</li>
     * </ul>
     * 
     * @param filePath File path (may be null)
     * @return Optional containing session ID if file path matches pattern, empty Optional otherwise
     */
    public static Optional<Long> extractSessionId(String filePath) {
        if (filePath == null) {
            return Optional.empty();
        }

        Matcher matcher = SESSION_PATH_PATTERN.matcher(filePath);
        if (!matcher.find()) {
            // Not a session file
            return Optional.empty();
        }

        try {
            Long sessionId = Long.parseLong(matcher.group(1));
            return Optional.of(sessionId);
        } catch (NumberFormatException e) {
            // Invalid session ID format
            return Optional.empty();
        }
    }
}
