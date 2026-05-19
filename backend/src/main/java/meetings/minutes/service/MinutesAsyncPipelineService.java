package meetings.minutes.service;

import meetings.accounts.entity.User;
import meetings.minutes.service.model.MinutesAsyncRequestDto;
import meetings.minutes.service.model.MinutesAsyncStatusDto;

/**
 * 비동기 회의록 생성 파이프라인 서비스 계약이다.
 *
 * <p>
 * 호출자/맥락: `MinutesAsyncController`가 작업 시작 시 호출하고,
 * `MinutesAsyncPollingScheduler`가 작업 진행(poll) 시 호출한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비동기 작업 엔티티 생성 및 초기 상태 설정</li>
 *   <li>STT submit/poll 및 Minutes 생성 오케스트레이션</li>
 *   <li>작업 성공/실패 확정과 알림 트리거</li>
 * </ul>
 *
 * <p>
 * 아주 친절한 설명: 이 인터페이스는 긴 처리 과정을 단계별로 나눠 관리한다.
 * 클라이언트는 jobId로 상태를 추적하고, 내부에서는 scheduler가 진행 단계를 밀어준다.
 */
public interface MinutesAsyncPipelineService {

    /**
     * 비동기 회의록 생성 작업을 시작한다.
     *
     * <p>
     * 데이터 흐름: Controller request -> Job(PENDING) 생성 -> processJob 비동기 실행
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 즉시 `jobId`를 반환해 사용자 대기 시간을 줄인다.
     * 실제 STT/Minutes 생성은 백그라운드에서 이어서 진행된다.
     *
     * @param user 요청을 시작한 사용자 엔티티
     * @param request 세션/템플릿/회의일시를 담은 비동기 요청 DTO
     * @return 생성된 비동기 작업 ID
     */
    Long startJob(User user, MinutesAsyncRequestDto request);

    MinutesAsyncStatusDto getJobStatus(User user, Long jobId);

    /**
     * 비동기 작업 본 처리(submit 단계)를 수행한다.
     *
     * <p>
     * 호출자/맥락: `startJob` 내부에서 self-proxy를 통해 `@Async` 실행을 보장하기 위해 호출된다.
     * 외부 클라이언트는 직접 호출하지 않고 `startJob`을 사용해야 한다.
     * 반환값: 반환값 없음
     *
     * @param jobId 처리할 비동기 작업 ID
     * @param user 작업 요청 사용자 컨텍스트
     * @param request 작업 요청 DTO
     */
    void processJob(Long jobId, User user, MinutesAsyncRequestDto request);

    /**
     * 기존 비동기 작업을 polling하여 다음 단계로 진행시킨다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPollingScheduler`가 주기적으로 호출한다.
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 "아직 진행 중인지" 또는 "완료/실패인지"를 판단해
     * 상태를 전이시키고 필요하면 다음 poll 시각을 예약한다.
     * 반환값: 반환값 없음
     *
     * @param jobId polling 대상 작업 ID
     */
    void pollJob(Long jobId);

    /**
     * Recovers an asynchronous job stuck in PENDING status and restarts processing.
     *
     * <p>
     * Caller/Context: Called by `MinutesAsyncPollingScheduler` when a stuck PENDING job is discovered.
     *
     * <p>
     * Description: Restores the user context and request data to re-invoke `processJob`.
     *
     * @param jobId The ID of the asynchronous job to recover
     */
    void recoverJob(Long jobId);
}
