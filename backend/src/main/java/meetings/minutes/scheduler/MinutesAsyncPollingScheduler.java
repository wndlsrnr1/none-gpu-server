package meetings.minutes.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.MinutesAsyncPipelineService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 비동기 회의록 작업 polling 스케줄러이다.
 *
 * <p>
 * 호출자/맥락: Spring Scheduler가 `minutes.async.polling.interval-ms` 주기로 이 컴포넌트를 실행한다.
 * `APP_MODE=scheduler` 환경에서만 활성화되어 API 노드와 polling 책임을 분리한다.
 *
 * <p>
 * 데이터 흐름: Scheduler tick -> poll 대상 조회 -> PipelineService.pollJob(jobId)
 *
 * <p>
 * 부작용: DB 조회 및 외부 STT polling/Minutes 생성 흐름 트리거(서비스 내부)
 *
 * <p>
 * 아주 친절한 설명: 이 클래스는 "지금 확인할 차례인 작업"만 골라서 처리한다.
 * 각 작업 실패는 개별 try-catch로 감싸 전체 루프가 중단되지 않게 설계되어 있다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "APP_MODE", havingValue = "scheduler")
public class MinutesAsyncPollingScheduler {

    private final MinutesAsyncJobRepository minutesAsyncJobRepository;
    private final MinutesAsyncPipelineService minutesAsyncPipelineService;

    /**
     * polling 시각이 된 RUNNING 작업들을 조회해 상태 진행을 시도한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 한 작업에서 예외가 나도 다음 작업은 계속 처리한다.
     * 따라서 일시 장애가 있어도 스케줄러 전체가 멈추지 않는다.
     */
    @Scheduled(fixedDelayString = "${minutes.async.polling.interval-ms:10000}")
    public void pollPendingJobs() {
        LocalDateTime now = LocalDateTime.now();
        
        // 1. Recover stuck PENDING jobs (created more than 5 minutes ago)
        recoverStuckPendingJobs(now.minusMinutes(5));

        // 2. Poll RUNNING jobs
        pollRunningJobs(now);
    }

    private void recoverStuckPendingJobs(LocalDateTime threshold) {
        List<MinutesAsyncJob> stuckJobs = minutesAsyncJobRepository
                .findTop100ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
                        MinutesAsyncJobStatus.PENDING,
                        threshold);

        for (MinutesAsyncJob job : stuckJobs) {
            try {
                log.info("Attempting to recover stuck PENDING job. jobId={}", job.getId());
                minutesAsyncPipelineService.recoverJob(job.getId());
            } catch (Exception e) {
                log.error("Failed to recover stuck PENDING job. jobId={}", job.getId(), e);
            }
        }
    }

    private void pollRunningJobs(LocalDateTime now) {
        List<MinutesAsyncJob> pollTargets = minutesAsyncJobRepository
                .findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(
                        MinutesAsyncJobStatus.RUNNING,
                        now);

        for (MinutesAsyncJob job : pollTargets) {
            try {
                minutesAsyncPipelineService.pollJob(job.getId());
            } catch (Exception e) {
                log.error("Failed to poll async minutes job. jobId={}", job.getId(), e);
            }
        }
    }
}
