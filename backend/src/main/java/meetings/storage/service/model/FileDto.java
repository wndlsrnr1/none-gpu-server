package meetings.storage.service.model;

import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Service DTO containing file information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring file information.
 * Converted from Entity and can be used by other services that need file
 * information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileDto {

    /** File ID. */
    private Long id;

    /** Path to the file in storage. */
    private String filePath;

    /** File size in bytes. */
    private Long sizeBytes;

    /** File extension. */
    private String extension;

    /** Audio file duration in seconds. */
    private Long durationSec;

    /** File status. */
    private FileStatus status;

    /** Time when the file was created. */
    private LocalDateTime createdAt;

    /** Time when the file was last updated. */
    private LocalDateTime updatedAt;

    /** Time when the file was deleted. */
    private LocalDateTime deletedAt;

    /**
     * Creates a FileDto from a File entity.
     * 
     * @param file File entity (must not be null)
     * @return Created FileDto
     */
    public static FileDto of(File file) {
        if (file == null) {
            return null;
        }

        return FileDto.builder()
                .id(file.getId())
                .filePath(file.getFilePath())
                .sizeBytes(file.getSizeBytes())
                .extension(file.getExtension())
                .durationSec(file.getDurationSec())
                .status(file.getStatus())
                .createdAt(file.getCreatedAt())
                .updatedAt(file.getUpdatedAt())
                .deletedAt(file.getDeletedAt())
                .build();
    }
}
