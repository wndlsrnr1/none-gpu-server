package meetings.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 워커 모드 실행기 / Worker mode runner.
 * 
 * <p>
 * 맥락: {@code APP_MODE=worker} 설정 시 활성화되며, 비동기 작업 처리를 담당합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>워커 모드 활성화 로깅</li>
 *   <li>비동기 작업 소비 로직 실행 준비</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Spring Boot Startup -> WorkerRunner -> Background Job Processing
 *
 * <p>
 * 부작용: HTTP 서버를 시작하지 않고 백그라운드 작업 처리에 집중함
 * 
 * <p>
 * This class is only activated when {@code APP_MODE=worker} is set,
 * and is responsible for asynchronous task processing.
 * 
 * <p>
 * Worker mode is for processing long-running tasks or background jobs.
 * For example, it processes tasks from a queue such as email sending, file processing, external API calls, etc.
 * 
 * <p>
 * In this mode, the HTTP server is not started, and it focuses solely on task processing.
 * 
 * <p>
 * Currently, only the basic structure is implemented, and actual task consumption logic will be implemented later.
 */
@Component
@ConditionalOnProperty(name = "APP_MODE", havingValue = "worker")
public class WorkerRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(WorkerRunner.class);

    /**
     * Worker mode initialization method.
     * 
     * <p>
     * This method is automatically executed when the application starts,
     * and logs that Worker mode is activated.
     * 
     * <p>
     * Currently only performs logging, and actual asynchronous task consumption logic
     * will be implemented later.
     * 
     * @param args Arguments passed when the application starts (currently not used)
     */
    @Override
    public void run(ApplicationArguments args) {
        logger.info("Starting Worker mode - Async task processing enabled");
        // TODO: Implement asynchronous task consumption logic
    }
}
