package meetings.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.servlet.server.ServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 웹 서버 설정 클래스 / Web server configuration class.
 * 
 * <p>
 * 맥락: 애플리케이션 실행 모드에 따라 HTTP 서버 활성화 여부를 결정합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비-API 모드(Worker, Scheduler, Migrate)에서 HTTP 서버 비활성화</li>
 *   <li>포트 번호를 0으로 설정하여 서버 시작 방지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: AppModeConfig -> WebServerConfig -> ServletWebServerFactory
 *
 * <p>
 * 부작용: API 모드 이외의 환경에서 불필요한 네트워크 리소스 사용 방지
 * 
 * <p>
 * This class enables or disables the HTTP server based on the application mode.
 * 
 * <p>
 * For non-API modes (worker, scheduler, migrate), the HTTP server is not started.
 * This is because these modes do not need to handle HTTP requests.
 * 
 * <p>
 * Setting the port number to 0 prevents the server from starting,
 * which helps save resources and enhance security.
 */
@Configuration
public class WebServerConfig {

    /**
     * Creates a bean that disables the web server in Worker mode.
     * 
     * <p>
     * This method only runs when {@code APP_MODE=worker},
     * and returns a web server factory configured with port 0.
     * Port 0 means the server will not start.
     * 
     * @return Web server factory configured with port 0 (server will not start)
     */
    @Bean
    @ConditionalOnProperty(name = "APP_MODE", havingValue = "worker")
    public ServletWebServerFactory disableWebServerForWorker() {
        return new TomcatServletWebServerFactory(0);
    }

    /**
     * Creates a bean that disables the web server in Scheduler mode.
     * 
     * <p>
     * This method only runs when {@code APP_MODE=scheduler},
     * and returns a web server factory configured with port 0.
     * 
     * @return Web server factory configured with port 0 (server will not start)
     */
    @Bean
    @ConditionalOnProperty(name = "APP_MODE", havingValue = "scheduler")
    public ServletWebServerFactory disableWebServerForScheduler() {
        return new TomcatServletWebServerFactory(0);
    }

    /**
     * Creates a bean that disables the web server in Migrate mode.
     * 
     * <p>
     * This method only runs when {@code APP_MODE=migrate},
     * and returns a web server factory configured with port 0.
     * 
     * @return Web server factory configured with port 0 (server will not start)
     */
    @Bean
    @ConditionalOnProperty(name = "APP_MODE", havingValue = "migrate")
    public ServletWebServerFactory disableWebServerForMigrate() {
        return new TomcatServletWebServerFactory(0);
    }
}
