package meetings.admin.user.service;

/**
 * Service interface for backfilling company contexts for administrator accounts.
 */
public interface AdminCompanyContextBackfillService {

    /**
     * Ensures company contexts for existing administrator accounts.
     *
     * @return Number of administrator accounts processed
     */
    int backfillAdminCompanyContexts();
}
