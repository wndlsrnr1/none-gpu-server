package meetings.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.JobIdHolder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Configuration for asynchronous task execution.
 * 
 * <p>
 * This configuration defines the thread pool for minutes generation tasks and handles
 * task rejection by marking the corresponding job as FAILED.
 */
@Slf4j
@Configuration
@EnableAsync
@RequiredArgsConstructor
public class AsyncConfig implements AsyncConfigurer {

    @Lazy
    private final MinutesAsyncJobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    @Bean(name = "minutesAsyncExecutor")
    public TaskExecutor minutesAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("minutes-async-");

        // TaskDecorator to wrap Runnable with jobId from ThreadLocal
        executor.setTaskDecorator(runnable -> {
            Long jobId = JobIdHolder.get();
            if (jobId != null) {
                return new JobIdRunnable(runnable, jobId);
            }
            return runnable;
        });

        // Custom RejectedExecutionHandler to mark job as FAILED if pool is full
        executor.setRejectedExecutionHandler((runnable, exec) -> {
            if (runnable instanceof JobIdRunnable jobIdRunnable) {
                Long jobId = jobIdRunnable.getJobId();
                log.warn("Async task rejected for jobId={}. Marking job as FAILED.", jobId);
                markJobAsFailed(jobId);
            } else {
                log.warn("Async task rejected. No jobId associated.");
            }
        });

        executor.initialize();
        return executor;
    }

    private void markJobAsFailed(Long jobId) {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.executeWithoutResult(status -> {
            jobRepository.findById(jobId).ifPresent(job -> {
                if (!job.isTerminalStatus()) {
                    job.updateStatus(MinutesAsyncJobStatus.FAILED);
                    job.updateSttStatus(MinutesAsyncJobStatus.FAILED);
                    job.setErrorMessage("TASK_REJECTED: Thread pool is full and queue is at capacity.");
                    jobRepository.save(job);
                }
            });
        });
    }

    @Override
    public Executor getAsyncExecutor() {
        return minutesAsyncExecutor();
    }

    /**
     * ThreadPoolExecutor bean for Google Vertex AI async client.
     *
     * <p>
     * Configuration:
     * <ul>
     *   <li>Core pool size: 5</li>
     *   <li>Maximum pool size: 10</li>
     *   <li>Queue capacity: 100</li>
     *   <li>Keep alive time: 60 seconds</li>
     *   <li>Rejection policy: CallerRunsPolicy (backpressure handling)</li>
     * </ul>
     *
     * <p>
     * Caller/Context: Used by {@code GoogleVertexAsyncClient} to execute AI generation
     * tasks asynchronously without blocking the caller.
     *
     * <p>
     * 반환값: Configured ThreadPoolExecutor instance
     *
     * <p>
     * 아주 친절한 설명 (Very Friendly Explanation):
     * This thread pool handles AI processing tasks. When all threads are busy,
     * tasks wait in a queue. If the queue fills up (100 tasks), the caller
     * thread runs the task itself (backpressure handling).
     *
     * @return Configured ThreadPoolExecutor for async AI tasks
     */
    @Bean(name = "googleVertexThreadPool")
    public ThreadPoolExecutor googleVertexThreadPool() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                5,
                10,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    /**
     * Custom Runnable that carries the jobId for identification in RejectedExecutionHandler.
     */
    @RequiredArgsConstructor
    private static class JobIdRunnable implements Runnable {
        private final Runnable delegate;
        private final Long jobId;

        public Long getJobId() {
            return jobId;
        }

        @Override
        public void run() {
            delegate.run();
        }
    }
}
