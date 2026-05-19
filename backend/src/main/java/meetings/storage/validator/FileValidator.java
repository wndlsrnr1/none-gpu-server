package meetings.storage.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.storage.config.StoragePolicyConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * Validator component for file-related business rules.
 * 
 * <p>
 * This class validates file-related business rules such as file size and file
 * extension.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>File size validation</li>
 * <li>File extension validation</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class FileValidator {

    /** Storage policy configuration (automatically injected by Spring). */
    private final StoragePolicyConfig policyConfig;

    /**
     * Validates that the file size does not exceed the maximum allowed size.
     * 
     * <p>
     * This method checks if the file size is within the allowed limit.
     * If no maxSize is provided, uses the maximum file size from policy
     * configuration (3GB).
     * 
     * @param file    MultipartFile to validate (must not be null)
     * @param maxSize Maximum allowed file size in bytes (null to use policy
     *                default)
     * @throws ClientException if the file size exceeds the maximum allowed size
     */
    public void validateFileSize(MultipartFile file, Long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "File is empty or null");
        }

        Long actualMaxSize = maxSize != null ? maxSize : policyConfig.getMaxFileSize();
        Long fileSize = file.getSize();

        if (fileSize > actualMaxSize) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "File size exceeds maximum allowed size. fileSize=%d bytes, maxSize=%d bytes"
                            .formatted(fileSize, actualMaxSize));
        }
    }

    /**
     * Validates that the file extension is in the allowed list.
     * 
     * <p>
     * This method extracts the file extension from the filename and checks if
     * it is in the allowed extensions set.
     * If no allowedExtensions is provided, uses the allowed extensions from policy
     * configuration.
     * 
     * @param fileName          Original filename to validate (must not be null)
     * @param allowedExtensions Set of allowed file extensions (null to use policy
     *                          default)
     * @throws ClientException if the file extension is not in the allowed list
     */
    public void validateFileExtension(String fileName, Set<String> allowedExtensions) {
        if (fileName == null || fileName.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "File name is null or blank");
        }

        Set<String> actualAllowedExtensions = allowedExtensions != null
                ? allowedExtensions
                : policyConfig.getAllowedExtensions();

        String extension = extractExtension(fileName);
        if (extension == null || extension.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "File has no extension. fileName=%s".formatted(fileName));
        }

        String lowerExtension = extension.toLowerCase();
        if (!actualAllowedExtensions.contains(lowerExtension)) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "File extension not allowed. extension=%s, allowedExtensions=%s"
                            .formatted(extension, actualAllowedExtensions));
        }
    }

    /**
     * Extracts the file extension from a filename.
     * 
     * <p>
     * This method extracts the extension from the filename by finding the last
     * dot and returning the substring after it.
     * 
     * @param fileName Filename to extract extension from (must not be null)
     * @return File extension (without dot), or null if no extension found
     */
    private String extractExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }

        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return null;
        }

        return fileName.substring(lastDotIndex + 1);
    }
}
