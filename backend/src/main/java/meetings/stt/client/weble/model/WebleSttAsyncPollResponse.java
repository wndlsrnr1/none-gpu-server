package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Weble 비동기 STT 상태 조회 응답 모델이다. / Weble async STT poll response model.
 *
 * <p>
 * 호출자/맥락: `WebleSttAsyncClient.pollAsyncJob`가 Weble API JSON 응답을 역직렬화할 때 사용한다.
 * 이후 `SttAsyncPollResultDto`로 매핑되어 Minutes 비동기 파이프라인으로 전달된다.
 *
 * <p>
 * 데이터 흐름: Weble JSON -> WebleSttAsyncPollResponse -> SttAsyncPollResultDto -> Pipeline
 *
 * <p>
 * 아주 친절한 설명: `result`는 완료된 경우에만 채워질 수 있다.
 * 실패 정보는 `error`에 들어오며 구조가 유동적이라 `JsonNode`로 받는다.
 * 이 모델은 외부 응답 원형을 보존하는 역할을 한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttAsyncPollResponse {

    @JsonProperty("job_id")
    private String jobId;

    private String status;

    private String message;

    @JsonProperty("created_at")
    private Double createdAt;

    @JsonProperty("started_at")
    private Double startedAt;

    @JsonProperty("completed_at")
    private Double completedAt;

    private Double progress;

    private WebleSttAsyncResult result;

    private JsonNode error;

    @JsonProperty("callback_url")
    private String callbackUrl;
}
