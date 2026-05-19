package meetings.storage.scheduler;

import meetings.storage.service.FileRetentionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FileRetentionSchedulerTest {

    @Mock
    private FileRetentionService fileRetentionService;

    @InjectMocks
    private FileRetentionScheduler fileRetentionScheduler;

    @Test
    @DisplayName("cleanupExpiredFiles delegates to storage retention service only")
    void cleanupExpiredFiles_delegatesToService() {
        fileRetentionScheduler.cleanupExpiredFiles();

        verify(fileRetentionService).cleanupExpiredFiles();
    }

    @Test
    @DisplayName("scheduler is active only in APP_MODE=scheduler")
    void scheduler_hasAppModeCondition() {
        ConditionalOnProperty condition = FileRetentionScheduler.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(condition).isNotNull();
        assertThat(condition.name()).containsExactly("APP_MODE");
        assertThat(condition.havingValue()).isEqualTo("scheduler");
    }

    @Test
    @DisplayName("cleanup schedule uses property-driven cron and zone defaults")
    void cleanupExpiredFiles_hasPropertyDrivenSchedule() throws NoSuchMethodException {
        Method method = FileRetentionScheduler.class.getMethod("cleanupExpiredFiles");
        Scheduled scheduled = method.getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("${storage.retention.cleanup-cron:0 0 3 * * ?}");
        assertThat(scheduled.zone()).isEqualTo("${storage.retention.zone:Asia/Seoul}");
    }
}
