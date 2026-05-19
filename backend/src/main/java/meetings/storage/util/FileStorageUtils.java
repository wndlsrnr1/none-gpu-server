package meetings.storage.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility class providing pure functions for file storage operations.
 * 
 * <p>
 * This class provides pure functions used in the storage domain for file path
 * generation, file saving, and file deletion.
 * Pure functions always return the same output for the same input and have no
 * side effects (except for file I/O operations which are necessary).
 * 
 * <p>
 * Utils layer responsibilities:
 * <ul>
 * <li>Providing file path generation logic</li>
 * <li>Encapsulating file I/O operations</li>
 * <li>Providing utility features separated from business logic</li>
 * </ul>
 * 
 * <p>
 * All methods in this class are static methods, and the class cannot be
 * instantiated.
 */
public final class FileStorageUtils {

    /**
     * Private constructor to prevent instantiation.
     */
    private FileStorageUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Generates a file path for storing a file.
     * 
     * <p>
     * This method generates a relative file path based on the original filename.
     * The path format is: "{timestamp}_{sanitizedFileName}"
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * String filePath = FileStorageUtils.generateFilePath("audio.wav");
     * // Result: "20240101120000_audio.wav"
     * }</pre>
     * 
     * @param originalFileName Original filename (must not be null or blank)
     * @return Relative file path string
     */
    public static String generateFilePath(String originalFileName) {
        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException("Original file name must not be null or blank");
        }

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String sanitizedFileName = sanitizeFileName(originalFileName);

        return "%s_%s".formatted(timestamp, sanitizedFileName);
    }

    /**
     * Saves a MultipartFile to the specified target path.
     * 
     * <p>
     * This method saves the file content from MultipartFile to the target path
     * using try-with-resources to ensure proper resource management.
     * 
     * <p>
     * The parent directory is automatically created if it does not exist.
     * 
     * @param file       MultipartFile to save (must not be null)
     * @param targetPath Target path where the file should be saved (must not be
     *                   null)
     * @throws IOException if an I/O error occurs during file saving
     */
    public static void saveFileToStorage(MultipartFile file, Path targetPath) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be null or empty");
        }
        if (targetPath == null) {
            throw new IllegalArgumentException("Target path must not be null");
        }

        // Ensure parent directory exists
        ensureDirectoryExists(targetPath.getParent());

        // Save file using try-with-resources
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Deletes a file from storage.
     * 
     * <p>
     * This method deletes the file at the specified path if it exists.
     * If the file does not exist, this method does nothing.
     * 
     * @param filePath Path to the file to delete (must not be null)
     * @throws IOException if an I/O error occurs during file deletion
     */
    public static void deleteFileFromStorage(Path filePath) throws IOException {
        if (filePath == null) {
            throw new IllegalArgumentException("File path must not be null");
        }

        Files.deleteIfExists(filePath);
    }

    /**
     * Ensures that the specified directory exists.
     * 
     * <p>
     * This method creates the directory and all necessary parent directories
     * if they do not exist.
     * If the directory already exists, this method does nothing.
     * 
     * @param directoryPath Path to the directory to ensure (must not be null)
     * @throws IOException if an I/O error occurs during directory creation
     */
    public static void ensureDirectoryExists(Path directoryPath) throws IOException {
        if (directoryPath == null) {
            throw new IllegalArgumentException("Directory path must not be null");
        }

        Files.createDirectories(directoryPath);
    }

    /**
     * Gets file content as an InputStream.
     * 
     * <p>
     * This method opens a file and returns its content as an InputStream.
     * The caller is responsible for closing the InputStream using
     * try-with-resources.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * try (InputStream inputStream = FileStorageUtils.getFileContent(filePath)) {
     *     // Read from inputStream
     * }
     * }</pre>
     * 
     * @param filePath Path to the file to read (must not be null)
     * @return InputStream for reading the file content
     * @throws IOException if an I/O error occurs during file opening
     */
    public static InputStream getFileContent(Path filePath) throws IOException {
        if (filePath == null) {
            throw new IllegalArgumentException("File path must not be null");
        }

        return Files.newInputStream(filePath);
    }

    /**
     * Extracts file extension from filename.
     * 
     * <p>
     * This method extracts the file extension (without the dot) from the given
     * filename. Returns null if filename is null or has no extension.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * String extension = FileStorageUtils.extractFileExtension("audio.wav");
     * // Result: "wav"
     * 
     * String extension2 = FileStorageUtils.extractFileExtension("file");
     * // Result: null
     * }</pre>
     * 
     * @param filename Filename to extract extension from (may be null)
     * @return File extension without dot, or null if no extension found
     */
    public static String extractFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return null;
        }

        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == filename.length() - 1) {
            return null;
        }

        return filename.substring(lastDotIndex + 1);
    }

    /**
     * Sanitizes a filename by removing or replacing potentially dangerous
     * characters.
     * 
     * <p>
     * This method removes or replaces characters that could be used for path
     * traversal attacks or other security issues.
     * 
     * @param fileName Original filename to sanitize (must not be null)
     * @return Sanitized filename
     */
    private static String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return fileName;
        }

        // Remove path separators and other potentially dangerous characters
        String sanitized = fileName
                .replaceAll("[/\\\\]", "_") // Replace path separators
                .replaceAll("[<>:\"|?*]", "_") // Replace Windows reserved characters
                .replaceAll("\\s+", "_"); // Replace whitespace with underscore

        // Remove leading/trailing dots and spaces
        sanitized = sanitized.replaceAll("^[\\.\\s]+|[\\.\\s]+$", "");

        return sanitized;
    }
}
