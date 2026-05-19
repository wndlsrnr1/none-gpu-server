package meetings.storage.config;

import java.util.Set;

/**
 * 저장소 관련 정책 설정을 담는 클래스.
 *
 * <p>
 * 맥락: 저장소 도메인에서 사용하는 정책값(디렉토리명, 최대 크기, 허용 확장자 등)을 불변 객체로 관리.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>물리적 저장 경로(storageDir) 및 미디어 URL 접두사(mediaUrlPrefix) 제공</li>
 *   <li>업로드 가능한 최대 파일 크기(maxFileSize) 정책 정의</li>
 *   <li>허용되는 파일 확장자(allowedExtensions) 목록 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: StorageConfig -> StoragePolicyConfig 생성 -> 서비스/유틸리티에서 정책 참조
 *
 * <p>
 * 부작용: 없음 (불변 설정 객체)
 *
 * Class containing storage-related policies.
 * 
 * <p>
 * This class contains policy configuration values used in the storage domain.
 * Designed as an immutable object using constructor injection pattern,
 * with all fields declared as final so values cannot be changed after object
 * creation.
 * 
 * <p>
 * This class is created as a bean through {@code @Bean} methods in
 * {@link StorageConfig},
 * with values passed to the constructor.
 * 
 * <p>
 * Policy configuration examples:
 * <ul>
 * <li>Storage directory name</li>
 * <li>Maximum allowed file size</li>
 * <li>Allowed file extensions</li>
 * </ul>
 * 
 * <p>
 * This class uses constructor injection pattern with all fields declared as
 * final,
 * ensuring values are set only once in the constructor.
 */
public class StoragePolicyConfig {

    /**
     * Storage directory name.
     * 
     * <p>
     * This field stores the name of the storage directory relative to the project
     * root.
     * Default value is "volumes".
     */
    private final String storageDir;

    /**
     * Media URL prefix for serving files.
     * 
     * <p>
     * This field stores the URL prefix used to generate media URLs for files.
     * Default value is "/media".
     * Example: "/media/companies/1/templates/1/logos/logo.png"
     */
    private final String mediaUrlPrefix;

    /**
     * Maximum allowed file size in bytes (3GB).
     * 
     * <p>
     * This field stores the maximum file size allowed for uploads.
     * Default value is 3GB (3 * 1024 * 1024 * 1024 bytes).
     */
    private final Long maxFileSize;

    /**
     * Set of allowed file extensions.
     * 
     * <p>
     * This field stores the set of file extensions that are allowed for uploads.
     * Extensions are case-insensitive and stored in lowercase.
     * Default value includes common audio, video, and document formats including
     * webm.
     */
    private final Set<String> allowedExtensions;

    /**
     * Creates a storage policy configuration object.
     * 
     * <p>
     * Uses constructor injection pattern to set all policy values at once.
     * This constructor is called from {@code @Bean} methods in
     * {@link StorageConfig}
     * in the form
     * {@code new StoragePolicyConfig("volumes", maxFileSize, allowedExtensions, "/media")}.
     * 
     * <p>
     * Policy configuration values:
     * <ul>
     * <li>Storage directory: "volumes"</li>
     * <li>Maximum file size: 3GB</li>
     * <li>Allowed extensions: wav, mp3, m4a, aac, flac, ogg, wma, mp4, avi, mov,
     * mkv, webm, pdf, doc, docx, txt</li>
     * <li>Media URL prefix: "/media"</li>
     * </ul>
     * 
     * @param storageDir        Storage directory name (must not be null or empty)
     * @param maxFileSize       Maximum allowed file size in bytes (must not be
     *                          null)
     * @param allowedExtensions Set of allowed file extensions (must not be null)
     * @param mediaUrlPrefix    Media URL prefix for serving files (must not be null or empty)
     */
    public StoragePolicyConfig(String storageDir, Long maxFileSize, Set<String> allowedExtensions, String mediaUrlPrefix) {
        this.storageDir = storageDir;
        this.maxFileSize = maxFileSize;
        this.allowedExtensions = allowedExtensions;
        this.mediaUrlPrefix = mediaUrlPrefix;
    }

    /**
     * Returns the storage directory name.
     * 
     * @return Storage directory name
     */
    public String getStorageDir() {
        return storageDir;
    }

    /**
     * Returns the maximum allowed file size in bytes.
     * 
     * @return Maximum allowed file size in bytes
     */
    public Long getMaxFileSize() {
        return maxFileSize;
    }

    /**
     * Returns the set of allowed file extensions.
     * 
     * @return Set of allowed file extensions
     */
    public Set<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    /**
     * Returns the media URL prefix for serving files.
     * 
     * @return Media URL prefix
     */
    public String getMediaUrlPrefix() {
        return mediaUrlPrefix;
    }
}
