package meetings.bookmark.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 북마크 도메인 관련 설정을 관리하는 설정 클래스 / Configuration class for managing bookmark domain-related settings.
 * 
 * <p>
 * 맥락: 북마크 도메인에서 사용되는 정책 설정 등을 Spring Bean으로 등록하여 중앙 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>설정 객체 생성 및 Spring Bean 등록</li>
 *   <li>정책 설정 값의 중앙 관리</li>
 *   <li>환경별 정책 설정 지원</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Hardcoded values -> BookmarkPolicyConfig -> Spring Container
 *
 * <p>
 * 부작용: 애플리케이션 기동 시 Spring 컨텍스트에 북마크 정책 빈 등록
 * 
 * <p>
 * This class creates and registers as Spring beans the configuration objects
 * used in the bookmark domain.
 * Uses constructor injection pattern to create configuration objects, enabling
 * centralized management
 * of configuration values in one place.
 * 
 * <p>
 * Config layer responsibilities:
 * <ul>
 * <li>Creating configuration objects and registering them as Spring beans</li>
 * <li>Centralized management of policy configuration values</li>
 * <li>Support for environment-specific policy settings (profile-based extension
 * possible)</li>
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
 * <li>Maximum bookmark count: 100 (per user)</li>
 * <li>Auto cleanup enabled: false</li>
 * <li>Auto cleanup target elapsed days: 365 days</li>
 * </ul>
 * 
 * <p>
 * If profile-based configuration is needed in the future, the {@code @Profile}
 * annotation can be used
 * to set different policy values for each environment.
 */
@Configuration
public class BookmarkConfig {

    /**
     * Creates and registers a bookmark policy configuration object as a Spring
     * bean.
     * 
     * <p>
     * This method uses constructor injection pattern to create a
     * {@link BookmarkPolicyConfig} object.
     * The created object is registered as a bean in the Spring container and can be
     * injected
     * and used in the service layer.
     * 
     * <p>
     * Policy configuration values:
     * <ul>
     * <li>Maximum bookmark count: 100</li>
     * <li>Auto cleanup enabled: false</li>
     * <li>Auto cleanup target elapsed days: 365 days</li>
     * </ul>
     * 
     * @return Bookmark policy configuration object
     */
    @Bean
    public BookmarkPolicyConfig bookmarkPolicyConfig() {
        return new BookmarkPolicyConfig(
                100, // maxBookmarkCountPerUser
                false, // enableAutoCleanup
                365 // autoCleanupDays
        );
    }
}
