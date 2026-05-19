package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비동기 STT 상태 조회 결과 DTO이다. / Async STT poll result DTO.
 *
 * <p>
 * 호출자/맥락: `SttAsyncClient` 구현체가 외부 응답을 내부 표준 포맷으로 변환할 때 생성한다.
 * `MinutesAsyncPipelineServiceImpl.pollJob`은 이 DTO를 기준으로 상태 전이를 수행한다.
 *
 * <p>
 * 데이터 흐름: External Poll Response -> SttAsyncPollResultDto -> Minutes Async Pipeline
 *
 * <p>
 * 아주 친절한 설명: 이 객체는 "아직 진행 중인지"와 "끝났는지"를 빠르게 판단하도록 돕는다.
 * 완료 상태면 `result`를 읽고, 실패 상태면 `error`를 읽는 흐름으로 사용된다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttAsyncPollResultDto {

    private String jobId;
    private SttAsyncStatus status;
    private String message;
    private Double createdAt;
    private Double startedAt;
    private Double completedAt;
    private Double progress;
    private SttResultDto result;
    private String error;

    /**
     * 완료 상태인지 확인한다.
     *
     * <p>
     * 반환값: status가 `COMPLETED`인 경우 `true`
     *
     * <p>
     * 아주 친절한 설명: 완료가 `true`여도 실제 `result`가 없는 비정상 응답이 있을 수 있다.
     * 호출부에서는 `result` null 여부를 함께 검증해야 안전하다.
     *
     * @return 완료 상태 여부
     */
    public boolean isCompleted() {
        return status == SttAsyncStatus.COMPLETED;
    }

    /**
     * 실패 상태인지 확인한다.
     *
     * <p>
     * 반환값: status가 `FAILED`인 경우 `true`
     *
     * <p>
     * 아주 친절한 설명: 실패로 판단되면 파이프라인은 재시도 대신 실패 종료 분기로 진입한다.
     *
     * @return 실패 상태 여부
     */
    public boolean isFailed() {
        return status == SttAsyncStatus.FAILED;
    }

    /**
     * 종료 상태(완료/실패)인지 확인한다.
     *
     * <p>
     * 호출자/맥락: polling 루프에서 재시도 여부를 결정할 때 사용한다.
     *
     * <p>
     * 아주 친절한 설명: terminal은 "더 이상 기다리지 않아도 되는 상태"를 뜻한다.
     * `PENDING`이나 `PROCESSING`은 terminal이 아니므로 다음 poll을 예약한다.
     *
     * @return 종료 상태 여부
     */
    public boolean isTerminal() {
        return status != null && status.isTerminal();
    }
}
