package meetings.minutes.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.client.error.AiProviderFailure;

/**
 * 비동기 AI 회의록 생성 job polling 결과 DTO다.
 *
 * <p>
 * 호출자/맥락: {@code MinutesAsyncClient} 구현체가 AI job 상태를 조회한 뒤 생성하고,
 * {@code MinutesAsyncPipelineService}가 단계 전환과 실패 저장에 사용한다.
 *
 * <p>
 * 데이터 흐름: AI 실행 결과/Future 상태 -> AiAsyncPollResultDto -> Minutes async pipeline.
 *
 * <p>
 * 설명: provider 실패가 구조화되어 있으면 {@code providerFailure}에 보존된다.
 * public 사용자 메시지는 {@code error}, 개발자 상세는 {@code providerFailure}가 나눠 가진다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiAsyncPollResultDto {

    /** 내부 비동기 AI job 식별자다. */
    private String jobId;

    /** 현재 AI job 상태다. */
    private AiAsyncStatus status;

    /** COMPLETED 상태일 때 채워지는 생성 회의록 결과다. */
    private MinutesResultDto result;

    /** FAILED 상태일 때 채워지는 사용자 안전 오류 메시지다. */
    private String error;

    /**
     * provider에서 온 구조화 실패 정보다.
     *
     * <p>
     * 설명: pipeline은 이 값이 있을 때 DB 개발자 컬럼과 전용 로그를 채운다.
     * 값이 없으면 기존 문자열 실패로 처리한다.
     */
    private AiProviderFailure providerFailure;

    /**
     * AI job이 성공 완료 상태인지 확인한다.
     *
     * <p>
     * 설명: null 상태는 완료로 보지 않는다.
     *
     * @return 상태가 {@code COMPLETED}이면 {@code true}
     */
    public boolean isCompleted() {
        return status == AiAsyncStatus.COMPLETED;
    }

    /**
     * AI job이 실패 상태인지 확인한다.
     *
     * <p>
     * 설명: provider 상세 존재 여부와 무관하게 상태만 확인한다.
     *
     * @return 상태가 {@code FAILED}이면 {@code true}
     */
    public boolean isFailed() {
        return status == AiAsyncStatus.FAILED;
    }

    /**
     * AI job 상태가 terminal인지 확인한다.
     *
     * <p>
     * 설명: null 상태는 terminal로 보지 않는다.
     *
     * @return 완료 또는 실패 상태이면 {@code true}
     */
    public boolean isTerminal() {
        return status != null && status.isTerminal();
    }
}
