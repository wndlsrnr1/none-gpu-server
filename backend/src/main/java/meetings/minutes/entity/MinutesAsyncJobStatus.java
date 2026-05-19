package meetings.minutes.entity;

/**
 * 비동기 회의록 생성 작업의 진행 상태를 정의하는 열거형.
 *
 * <p>
 * 맥락: {@link MinutesAsyncJob} 엔티티에서 작업의 현재 단계 및 결과를 나타내기 위해 사용된다.
 *
 * <p>
 * 값:
 * <ul>
 *   <li>PENDING: 작업 대기 중</li>
 *   <li>RUNNING: 작업 진행 중</li>
 *   <li>SUCCEEDED: 작업 성공</li>
 *   <li>FAILED: 작업 실패</li>
 *   <li>CANCELLED: 작업 취소</li>
 * </ul>
 */
public enum MinutesAsyncJobStatus {
    PENDING,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED
}
