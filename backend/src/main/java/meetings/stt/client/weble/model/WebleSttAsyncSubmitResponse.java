package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Weble 비동기 STT 제출 응답 모델이다. / Weble async STT submit response model.
 *
 * <p>
 * 호출자/맥락: `WebleSttAsyncClient.submitAsyncJob`에서 제출 API 응답을 파싱할 때 사용한다.
 * `job_id`는 이후 polling 단계의 필수 키로 사용된다.
 *
 * <p>
 * 데이터 흐름: Weble JSON -> WebleSttAsyncSubmitResponse -> SttAsyncSubmitResultDto
 *
 * <p>
 * 아주 친절한 설명: 이 응답의 핵심은 `job_id`다.
 * 이 값이 없으면 작업을 추적할 수 없어 즉시 오류로 처리해야 한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttAsyncSubmitResponse {

    @JsonProperty("job_id")
    private String jobId;

    private String status;

    private String message;

    private Double timestamp;
}
