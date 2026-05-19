package meetings.storage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

/**
 * 저장소 도메인 관련 설정을 관리하는 구성 클래스.
 *
 * <p>
 * 맥락: 저장소 정책(StoragePolicyConfig)과 물리적 경로(StoragePaths)를 Spring 빈으로 등록하고 초기화.
 *
 * <p>
 * 책임:
 * <ul>
 * <li>저장소 정책값(최대 크기, 허용 확장자 등) 정의 및 빈 등록</li>
 * <li>저장소 루트 디렉토리 생성 및 절대 경로 정규화</li>
 * <li>애플리케이션 시작 시 필요한 물리적 저장 환경 준비</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 시스템 환경 정보 -> StorageConfig -> StoragePolicyConfig/StoragePaths 빈 생성
 *
 * <p>
 * 부작용: 애플리케이션 시작 시 지정된 경로에 물리적 디렉토리 생성 발생
 *
 * Configuration class for managing storage domain-related settings.
 * 
 * <p>
 * This class creates and registers as Spring beans the configuration objects
 * used in the storage domain.
 * Uses constructor injection pattern to create configuration objects, enabling
 * centralized management of configuration values in one place.
 * 
 * <p>
 * Config layer responsibilities:
 * <ul>
 * <li>Creating configuration objects and registering them as Spring beans</li>
 * <li>Centralized management of policy configuration values</li>
 * <li>Storage root path initialization and directory creation</li>
 * </ul>
 * 
 * <p>
 * The {@code @Configuration} annotation indicates that this class is a Spring
 * configuration class.
 * Uses {@code @Bean} annotation to create configuration objects and register
 * them as Spring beans.
 * 
 * <p>
 * Policy configuration values:
 * <ul>
 * <li>Storage directory: "storage" (relative to project root)</li>
 * <li>Maximum file size: 3GB (3 * 1024 * 1024 * 1024 bytes)</li>
 * <li>Allowed extensions: jpg, jpeg, png, gif, bmp, webp, svg, ico, wav, mp3,
 * m4a, aac, flac, ogg, wma, mp4, avi, mov,
 * mkv, webm, pdf, doc, docx, hwp, txt</li>
 * </ul>
 * 
 * <p>
 * The storage path is automatically created if it does not exist.
 * The path is normalized and converted to absolute path for consistent usage.
 */
@Configuration
public class StorageConfig {

    /**
     * Creates and registers a storage policy configuration object as a Spring bean.
     * 
     * <p>
     * This method uses constructor injection pattern to create a
     * {@link StoragePolicyConfig} object.
     * The created object is registered as a bean in the Spring container and can be
     * injected and used in other beans.
     * 
     * <p>
     * Policy configuration values:
     * <ul>
     * <li>Storage directory: "storage"</li>
     * <li>Maximum file size: 3GB</li>
     * <li>Allowed extensions: jpg, jpeg, png, gif, bmp, webp, svg, ico, wav, mp3,
     * m4a, aac, flac, ogg, wma, mp4, avi, mov,
     * mkv, webm, pdf, doc, docx, hwp, txt</li>
     * <li>Media URL prefix: "/media"</li>
     * </ul>
     * 
     * @return Storage policy configuration object
     */
    @Bean
    public StoragePolicyConfig storagePolicyConfig() {
        Long maxFileSize = 3L * 1024 * 1024 * 1024; // 3GB
        Set<String> allowedExtensions = Set.of(
                // Image formats
                "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico",
                // Audio formats
                "wav", "mp3", "m4a", "aac", "flac", "ogg", "wma",
                // Video formats
                "mp4", "avi", "mov", "mkv", "webm",
                // Document formats
                "pdf", "doc", "docx", "hwp", "txt");
        return new StoragePolicyConfig("volumes", maxFileSize, allowedExtensions, "/media");
    }

    /**
     * Creates and registers a storage paths object as a Spring bean.
     * 
     * <p>
     * This method creates a {@link StoragePaths} object containing the root path
     * of the storage directory.
     * The storage directory is created automatically if it does not exist.
     * The path is normalized and converted to absolute path for consistent usage.
     * 
     * <p>
     * The storage path is constructed as: project root + storage directory name.
     * The project root is obtained from {@code System.getProperty("user.dir")}.
     * 
     * @param policyConfig Storage policy configuration (injected by Spring)
     * @return Storage paths object containing the root path
     * @throws IOException if the storage directory cannot be created
     */
    @Bean
    public StoragePaths storagePaths(StoragePolicyConfig policyConfig) throws IOException {
        String projectRoot = System.getProperty("user.dir");
        Path storagePath = Paths.get(projectRoot, policyConfig.getStorageDir());
        Files.createDirectories(storagePath);
        return new StoragePaths(storagePath.toAbsolutePath().normalize());
    }

    @Bean
    public StorageRetentionPolicyConfig storageRetentionPolicyConfig(
            @Value("${storage.retention.zone:Asia/Seoul}") String zone,
            @Value("${storage.retention.retention-days:7}") int retentionDays,
            @Value("${storage.retention.batch-size:100}") int batchSize,
            @Value("${storage.retention.path-prefix:sessions/}") String pathPrefix) {
        return new StorageRetentionPolicyConfig(zone, retentionDays, batchSize, pathPrefix);
    }
}
