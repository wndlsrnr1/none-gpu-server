package meetings.storage.service;

/**
 * Service contract for expiring retained storage files.
 */
public interface FileRetentionService {

    /**
     * Marks expired files as deleted and retries physical cleanup for deleted files.
     */
    void cleanupExpiredFiles();
}
