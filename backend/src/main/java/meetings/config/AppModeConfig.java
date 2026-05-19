package meetings.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 애플리케이션 실행 모드 설정을 관리하는 클래스 / Class that manages application mode configuration.
 * 
 * <p>
 * 맥락: 환경 변수 {@code APP_MODE}를 읽어 현재 애플리케이션이 어떤 역할(API, Worker, Scheduler, Migrate)로 동작하는지 결정합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>현재 실행 모드 판단 및 제공</li>
 *   <li>모드별 활성화 여부 확인 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Environment Variable -> AppModeConfig -> Other Components (via isApiMode(), etc.)
 *
 * <p>
 * 부작용: 설정된 모드에 따라 특정 빈(Bean)의 활성화 여부가 결정됨
 * 
 * <p>
 * This class reads the {@code APP_MODE} value from environment variables or
 * configuration files
 * to determine which mode the application is currently running in.
 * 
 * <p>
 * Application modes are one of the following:
 * <ul>
 * <li>{@code api}: REST API server mode (default)</li>
 * <li>{@code worker}: Asynchronous task processing mode</li>
 * <li>{@code scheduler}: Periodic task scheduler mode</li>
 * <li>{@code migrate}: Database migration-only mode</li>
 * </ul>
 * 
 * <p>
 * Other components can use methods of this class when they need to check the
 * current mode.
 */
@Configuration
public class AppModeConfig {

    /**
     * Current application mode (read from APP_MODE environment variable, default:
     * "api").
     */
    @Value("${APP_MODE:api}")
    private String appMode;

    /**
     * Returns the current application mode.
     * 
     * @return Current mode string (one of "api", "worker", "scheduler", "migrate")
     */
    public String getAppMode() {
        return appMode;
    }

    /**
     * Checks if the current mode is API mode.
     * 
     * @return {@code true} if API mode, {@code false} otherwise
     */
    public boolean isApiMode() {
        return "api".equalsIgnoreCase(appMode);
    }

    /**
     * Checks if the current mode is Worker mode.
     * 
     * @return {@code true} if Worker mode, {@code false} otherwise
     */
    public boolean isWorkerMode() {
        return "worker".equalsIgnoreCase(appMode);
    }

    /**
     * Checks if the current mode is Scheduler mode.
     * 
     * @return {@code true} if Scheduler mode, {@code false} otherwise
     */
    public boolean isSchedulerMode() {
        return "scheduler".equalsIgnoreCase(appMode);
    }

    /**
     * Checks if the current mode is Migrate mode.
     * 
     * @return {@code true} if Migrate mode, {@code false} otherwise
     */
    public boolean isMigrateMode() {
        return "migrate".equalsIgnoreCase(appMode);
    }
}
