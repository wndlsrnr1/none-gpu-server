package meetings.storage.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.storage.service.FileRetentionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "APP_MODE", havingValue = "scheduler")
public class FileRetentionScheduler {

    private final FileRetentionService fileRetentionService;

    @Scheduled(
            cron = "${storage.retention.cleanup-cron:0 0 3 * * ?}",
            zone = "${storage.retention.zone:Asia/Seoul}"
    )
    public void cleanupExpiredFiles() {
        try {
            fileRetentionService.cleanupExpiredFiles();
        } catch (Exception e) {
            log.error("Failed to execute file retention cleanup", e);
        }
    }
}
