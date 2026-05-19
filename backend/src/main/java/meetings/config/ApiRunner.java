package meetings.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * API 모드 실행기 / API mode runner.
 * 
 * <p>
 * 맥락: {@code APP_MODE=api} 설정 시 활성화되며, 애플리케이션 시작 시 API 모드가 활성화되었음을 기록합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>API 모드 활성화 여부 로깅</li>
 *   <li>HTTP 서버 가용 상태 확인 지원</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Spring Boot Startup -> ApiRunner -> Log Output
 *
 * <p>
 * 부작용: 애플리케이션 시작 로그에 API 모드 시작 정보 출력
 * 
 * <p>
 * This class is only activated when {@code APP_MODE=api} is set,
 * and logs that API mode is activated when the application starts.
 * 
 * <p>
 * The {@code @ConditionalOnProperty} annotation ensures that this component is only created
 * when the {@code APP_MODE} value in environment variables or configuration files is "api".
 * The {@code matchIfMissing = true} option enables API mode as the default when {@code APP_MODE} is not set.
 * 
 * <p>
 * In API mode, the HTTP server starts and can handle REST API requests.
 */
@Component
@ConditionalOnProperty(name = "APP_MODE", havingValue = "api", matchIfMissing = true)
public class ApiRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(ApiRunner.class);

    /**
     * Method executed when the application starts.
     * 
     * <p>
     * Logs that API mode is activated.
     * This method is executed after the Spring Boot application is fully initialized.
     * 
     * @param args Arguments passed when the application starts (currently not used)
     */
    @Override
    public void run(ApplicationArguments args) {
        logger.info("Starting API mode - HTTP server will be available");
    }
}
