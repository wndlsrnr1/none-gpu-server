package meetings.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;

/**
 * 스케줄러 모드 실행기 / Scheduler mode runner.
 * 
 * <p>
 * 맥락: {@code APP_MODE=scheduler} 설정 시 활성화되며, 주기적으로 실행되는 작업을 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>스케줄링 기능 활성화 ({@code @EnableScheduling})</li>
 *   <li>스케줄러 모드 활성화 로깅</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Spring Boot Startup -> SchedulerRunner -> Scheduled Tasks
 *
 * <p>
 * 부작용: 정해진 시간에 따라 백그라운드 작업이 자동 실행됨
 * 
 * <p>
 * This class is only activated when {@code APP_MODE=scheduler} is set,
 * and manages periodically executed tasks (scheduled tasks).
 * 
 * <p>
 * Scheduler mode processes tasks that must be automatically executed at predetermined times.
 * For example, daily data backup at midnight, weekly report generation on Mondays, etc.
 * 
 * <p>
 * The {@code @EnableScheduling} annotation enables methods annotated with {@code @Scheduled}
 * in this application to be automatically executed.
 * 
 * <p>
 * In this mode, the HTTP server is not started, and it focuses solely on scheduled task processing.
 * 
 * <p>
 * Currently, only the basic structure is implemented, and actual scheduled tasks will be implemented later.
 */
@Component
@ConditionalOnProperty(name = "APP_MODE", havingValue = "scheduler")
@EnableScheduling
public class SchedulerRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(SchedulerRunner.class);

    /**
     * Scheduler mode initialization method.
     * 
     * <p>
     * This method is automatically executed when the application starts,
     * and logs that Scheduler mode is activated.
     * 
     * <p>
     * Currently only performs logging, and actual scheduled tasks are
     * implemented as methods with {@code @Scheduled} annotation in other classes.
     * 
     * @param args Arguments passed when the application starts (currently not used)
     */
    @Override
    public void run(ApplicationArguments args) {
        logger.info("Starting Scheduler mode - Scheduled tasks enabled");
        // TODO: Implement @Scheduled tasks
    }
}
