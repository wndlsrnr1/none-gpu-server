package meetings.storage.config;

/**
 * Immutable configuration for storage retention cleanup.
 */
public class StorageRetentionPolicyConfig {

    private final String zone;
    private final int retentionDays;
    private final int batchSize;
    private final String pathPrefix;

    public StorageRetentionPolicyConfig(
            String zone,
            int retentionDays,
            int batchSize,
            String pathPrefix) {
        this.zone = zone;
        this.retentionDays = retentionDays;
        this.batchSize = batchSize;
        this.pathPrefix = pathPrefix;
    }

    public String getZone() {
        return zone;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public String getPathPrefix() {
        return pathPrefix;
    }
}
