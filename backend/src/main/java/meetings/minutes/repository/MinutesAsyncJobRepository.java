package meetings.minutes.repository;

import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * MinutesAsyncJob 엔티티에 대한 리포지토리 인터페이스.
 *
 * <p>
 * 맥락: Minutes 도메인 내에서 비동기 AI 요약 생성 작업의 상태를 추적하고 관리하기 위해 사용된다.
 * 서비스 계층에서 비동기 작업의 진행 상태를 조회하거나 업데이트할 때 호출된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 ID를 기반으로 비동기 작업 정보 조회</li>
 *   <li>작업 상태별(대기, 진행 중, 완료, 실패 등) 목록 조회</li>
 *   <li>비동기 작업의 영속성 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> Repository -> DB (minutes_async_jobs 테이블)
 *
 * <p>
 * 부작용: DB 조회 및 상태 변경 반영
 */
@Repository
public interface MinutesAsyncJobRepository extends JpaRepository<MinutesAsyncJob, Long> {
    
    /**
     * 세션 ID로 비동기 작업을 조회한다.
     *
     * <p>
     * 호출자/맥락: 동일 세션에 대한 최근 작업 조회 또는 회귀 테스트 검증에 사용된다.
     *
     * @param sessionId 세션 ID
     * @return 비동기 작업 정보 (Optional)
     */
    Optional<MinutesAsyncJob> findBySessionId(Long sessionId);

    Optional<MinutesAsyncJob> findTopBySessionIdOrderByCreatedAtDescIdDesc(Long sessionId);
    
    /**
     * 특정 상태의 비동기 작업 목록을 조회한다.
     *
     * <p>
     * 호출자/맥락: 운영 점검이나 상태별 집계/디버깅 코드에서 활용된다.
     *
     * @param status 작업 상태
     * @return 비동기 작업 목록
     */
    List<MinutesAsyncJob> findByStatus(MinutesAsyncJobStatus status);

    long countByStatusAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThan(
            MinutesAsyncJobStatus status,
            LocalDateTime start,
            LocalDateTime end);

    List<MinutesAsyncJob> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            LocalDateTime start,
            LocalDateTime end);

    List<MinutesAsyncJob> findTop5ByStatusOrderByUpdatedAtDesc(MinutesAsyncJobStatus status);

    /**
     * polling 시점이 도래한 RUNNING 작업을 최대 100건 조회한다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPollingScheduler.pollPendingJobs`가 주기적으로 호출한다.
     *
     * <p>
     * 데이터 흐름: Scheduler(now) -> Repository Query -> poll 대상 작업 리스트
     *
     * <p>
     * 아주 친절한 설명: 한 번에 모든 작업을 가져오지 않고 100건으로 제한해 부하를 제어한다.
     * `nextPollAt` 오름차순으로 가져와 오래 기다린 작업부터 먼저 처리한다.
     *
     * @param status 조회할 작업 상태(일반적으로 RUNNING)
     * @param nextPollAt polling 가능 기준 시각(이 시각 이하)
     * @return polling 대상 작업 목록(최대 100건)
     */
    List<MinutesAsyncJob> findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(
            MinutesAsyncJobStatus status,
            LocalDateTime nextPollAt);

    /**
     * Finds up to 100 jobs of a specific status created before a certain time.
     *
     * <p>
     * Caller/Context: Called by `MinutesAsyncPollingScheduler.pollPendingJobs` to recover stuck PENDING jobs.
     *
     * @param status The job status to query (typically PENDING)
     * @param createdAt The reference creation time (before this time)
     * @return List of jobs to be recovered (up to 100)
     */
    List<MinutesAsyncJob> findTop100ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
            MinutesAsyncJobStatus status,
            LocalDateTime createdAt);
}
