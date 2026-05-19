package meetings.storage.util;

import java.util.Set;

/**
 * Utility class for classifying file types based on file extensions.
 * 
 * <p>
 * This class provides pure functions for determining file types (audio, document, etc.)
 * based on file extensions. It centralizes file type classification logic to avoid
 * duplication across the codebase.
 * 
 * <p>
 * Following Effective Java Item 4 principle, this is a utility class that cannot
 * be instantiated. All methods are static.
 * 
 * <p>
 * File type categories:
 * <ul>
 * <li>Audio files: wav, mp3, m4a, aac, flac, ogg, wma, opus, webm</li>
 * <li>Document files: pdf, doc, docx, hwp, txt</li>
 * </ul>
 */
public final class FileTypeClassifier {

    /**
     * Private constructor to prevent instantiation.
     */
    private FileTypeClassifier() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Set of audio file extensions (case-insensitive).
     * 
     * <p>
     * Following Effective Java Item 30, using Set instead of magic strings.
     */
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(
            "wav", "mp3", "m4a", "aac", "flac", "ogg", "wma", "opus", "webm");

    /**
     * Set of document file extensions (case-insensitive).
     * 
     * <p>
     * Following Effective Java Item 30, using Set instead of magic strings.
     */
    private static final Set<String> DOCUMENT_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "hwp", "txt");

    /**
     * Checks if a file extension indicates an audio file.
     * 
     * <p>
     * This method checks if the file extension (without dot) matches any of the
     * known audio file extensions. The comparison is case-insensitive.
     * 
     * @param extension File extension without dot (e.g., "wav", "mp3") (may be null)
     * @return true if the extension indicates an audio file, false otherwise
     */
    public static boolean isAudioFile(String extension) {
        if (extension == null) {
            return false;
        }
        return AUDIO_EXTENSIONS.contains(extension.toLowerCase());
    }

    /**
     * Checks if a file extension indicates a document file.
     * 
     * <p>
     * This method checks if the file extension (without dot) matches any of the
     * known document file extensions. The comparison is case-insensitive.
     * 
     * @param extension File extension without dot (e.g., "pdf", "doc") (may be null)
     * @return true if the extension indicates a document file, false otherwise
     */
    public static boolean isDocumentFile(String extension) {
        if (extension == null) {
            return false;
        }
        return DOCUMENT_EXTENSIONS.contains(extension.toLowerCase());
    }

    /**
     * Determines if a file type should be charged for storage.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Audio files: charged for storage</li>
     * <li>Document files: charged for storage</li>
     * <li>Other file types: not charged</li>
     * </ul>
     * 
     * @param extension File extension without dot (e.g., "wav", "pdf") (may be null)
     * @return true if the file type should be charged for storage, false otherwise
     */
    public static boolean shouldChargeStorage(String extension) {
        return isAudioFile(extension) || isDocumentFile(extension);
    }
}
