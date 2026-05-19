package meetings.minutes.service;

/**
 * ThreadLocal holder to pass the jobId from the caller thread to the TaskDecorator.
 * 
 * <p>
 * This is used to associate a jobId with an asynchronous task so that if the task is rejected
 * by the executor, the RejectedExecutionHandler can identify which job failed.
 */
public class JobIdHolder {
    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    /**
     * Sets the jobId for the current thread.
     * 
     * @param jobId The ID of the MinutesAsyncJob
     */
    public static void set(Long jobId) {
        HOLDER.set(jobId);
    }

    /**
     * Gets the jobId for the current thread.
     * 
     * @return The ID of the MinutesAsyncJob, or null if not set
     */
    public static Long get() {
        return HOLDER.get();
    }

    /**
     * Clears the jobId for the current thread.
     */
    public static void clear() {
        HOLDER.remove();
    }
}
