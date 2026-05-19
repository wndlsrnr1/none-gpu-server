package meetings.admin.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.config.AppModeConfig;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Startup runner that repairs legacy administrator accounts without a company
 * context.
 */
@Component
@ConditionalOnProperty(name = "app.admin-company-context-backfill.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class AdminCompanyContextBackfillRunner implements ApplicationRunner {

    private final AdminCompanyContextBackfillService backfillService;
    private final AppModeConfig appModeConfig;

    @Override
    public void run(ApplicationArguments args) {
        if (!appModeConfig.isApiMode()) {
            return;
        }

        int processedCount = backfillService.backfillAdminCompanyContexts();
        log.info("Admin company context backfill completed. processedCount={}", processedCount);
    }
}
