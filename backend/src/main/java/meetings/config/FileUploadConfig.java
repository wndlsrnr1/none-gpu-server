package meetings.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 파일 업로드 설정 정보를 관리하는 클래스 / Configuration class for file upload settings.
 *
 * <p>
 * 맥락: 파일 업로드 관련 설정 값(최대 파일 크기 등)을 중앙에서 관리합니다.
 * 이 클래스는 로고 이미지 파일의 최대 크기 제한 등 파일 업로드 정책을 설정합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>프로퍼티 파일로부터 파일 업로드 관련 설정 로드</li>
 *   <li>최대 파일 크기 제한 값 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Properties File -> FileUploadConfig -> Services (e.g., MinutesPersistenceService)
 *
 * <p>
 * 부작용: 설정된 파일 크기 제한에 따라 업로드 가능한 파일의 크기가 결정됨
 *
 * <p>
 * This class manages file upload-related configuration values such as maximum
 * file size limits. Configuration values are loaded from application properties
 * files with sensible defaults.
 *
 * <p>
 * Main settings:
 * <ul>
 * <li>Maximum logo file size: 10MB (10,485,760 bytes) default</li>
 * </ul>
 */
@Configuration
@Getter
public class FileUploadConfig {

    /**
     * Maximum allowed size for logo image files in bytes.
     * Default: 10MB (10,485,760 bytes)
     */
    @Value("${app.file-upload.max-logo-file-size:10485760}")
    private Long maxLogoFileSizeBytes;
}
