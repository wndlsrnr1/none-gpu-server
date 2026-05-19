package meetings.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 저장소 시스템의 파일을 나타내는 엔티티.
 *
 * <p>
 * 맥락: 저장소 도메인 내에서 파일의 메타데이터(경로, 크기, 확장자 등)를 저장하며, 정책 관련 필드 없이 순수 파일 정보만 관리.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>파일의 저장 경로(filePath) 및 물리적 정보(sizeBytes, extension) 저장</li>
 *   <li>오디오 파일인 경우 재생 시간(durationSec) 기록</li>
 *   <li>파일의 현재 상태(AVAILABLE/DELETED) 및 삭제 일시 추적</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: FileStorageService -> File 엔티티 생성 -> DB 저장
 *
 * <p>
 * 부작용: 파일 삭제 시 상태값 변경 및 deletedAt 기록 (Soft Delete 지원)
 *
 * File entity representing a file in the storage system.
 * 
 * <p>
 * This entity stores file metadata. It is a pure file table without policy
 * columns (no expires_at, retention_type).
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>Path-based: Files are identified by file path</li>
 * <li>Status tracking: Files can be AVAILABLE or DELETED</li>
 * <li>Soft delete support: deletedAt field for optional soft delete
 * tracking</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>filePath: Path to the file in storage (required)</li>
 * <li>sizeBytes: File size in bytes</li>
 * <li>extension: File extension (nullable)</li>
 * <li>durationSec: Audio file duration in seconds (nullable, for audio files only)</li>
 * <li>status: File status (AVAILABLE/DELETED)</li>
 * <li>deletedAt: Optional deletion timestamp</li>
 * </ul>
 */
@Entity
@Table(name = "files", indexes = {
        @Index(name = "idx_file_status", columnList = "status"),
        @Index(name = "idx_file_created_at", columnList = "created_at"),
        @Index(name = "idx_file_physical_deleted_at", columnList = "physical_deleted_at")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class File {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Path to the file in storage.
     * 
     * <p>
     * This field stores the file path relative to the storage root.
     * Example: "sessions/123/audio.wav"
     */
    @Column(name = "file_path", nullable = false, length = 1000, unique = true)
    private String filePath;

    /**
     * File size in bytes.
     * 
     * <p>
     * This field stores the size of the file in bytes.
     */
    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    /**
     * File extension.
     * 
     * <p>
     * This field stores the file extension without the dot (e.g., "wav", "mp3").
     * This field is nullable and may be null if the file has no extension.
     */
    @Column(name = "extension", length = 20)
    private String extension;

    /**
     * Audio file duration in seconds.
     * 
     * <p>
     * This field stores the duration of audio files in seconds.
     * This field is nullable and is only set for audio files.
     * Duration is extracted from file metadata using Apache Tika.
     */
    @Column(name = "duration_sec")
    private Long durationSec;

    /**
     * File status.
     * 
     * <p>
     * This field represents the current state of the file.
     * Default value is AVAILABLE when a file is first created.
     * 
     * <p>
     * Status values:
     * <ul>
     * <li>AVAILABLE: File is available and can be accessed</li>
     * <li>DELETED: File has been marked as deleted</li>
     * </ul>
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private FileStatus status = FileStatus.AVAILABLE;

    /**
     * Time when the file was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the file was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Time when the file was deleted.
     * 
     * <p>
     * This field is optional and may be null.
     * It can be used for soft delete tracking.
     */
    @Column(name = "deleted_at", nullable = true)
    private LocalDateTime deletedAt;

    /**
     * Time when the physical file content was deleted from storage.
     */
    @Column(name = "physical_deleted_at", nullable = true)
    private LocalDateTime physicalDeletedAt;

    @Builder
    public File(String filePath, Long sizeBytes, String extension, Long durationSec, FileStatus status,
            LocalDateTime deletedAt, LocalDateTime physicalDeletedAt) {
        this.filePath = filePath;
        this.sizeBytes = sizeBytes;
        this.extension = extension;
        this.durationSec = durationSec;
        this.status = status != null ? status : FileStatus.AVAILABLE;
        this.deletedAt = deletedAt;
        this.physicalDeletedAt = physicalDeletedAt;
    }

    /**
     * Sets the ID of the file.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the file ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id File ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the file path.
     * 
     * @param filePath File path to set (must not be null)
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * Sets the file size in bytes.
     * 
     * @param sizeBytes File size in bytes to set (must not be null)
     */
    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    /**
     * Sets the file extension.
     * 
     * @param extension File extension to set (may be null)
     */
    public void setExtension(String extension) {
        this.extension = extension;
    }

    /**
     * Sets the audio file duration in seconds.
     * 
     * @param durationSec Duration in seconds to set (may be null)
     */
    public void setDurationSec(Long durationSec) {
        this.durationSec = durationSec;
    }

    /**
     * Sets the file status.
     * 
     * @param status Status to set (must not be null)
     */
    public void setStatus(FileStatus status) {
        this.status = status;
    }

    /**
     * Marks this file as logically deleted.
     *
     * @param deletedAt Deletion timestamp to record (must not be null)
     */
    public void markDeleted(LocalDateTime deletedAt) {
        this.status = FileStatus.DELETED;
        this.deletedAt = deletedAt;
    }

    /**
     * Marks physical file content as deleted.
     *
     * @param physicalDeletedAt Physical deletion completion timestamp
     */
    public void markPhysicalDeleted(LocalDateTime physicalDeletedAt) {
        this.physicalDeletedAt = physicalDeletedAt;
    }

    /**
     * Sets the creation timestamp of the file.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the creation time
     * when creating test data. In production, the timestamp is automatically set
     * by JPA Auditing when the entity is first saved.
     * 
     * @param createdAt Creation timestamp to set (may be null)
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Sets the last update timestamp of the file.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the update time
     * when creating test data. In production, the timestamp is automatically
     * updated by JPA Auditing when the entity is modified.
     * 
     * @param updatedAt Last update timestamp to set (may be null)
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Sets the deletion timestamp of the file.
     * 
     * @param deletedAt Deletion timestamp to set (may be null)
     */
    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
