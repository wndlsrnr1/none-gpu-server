package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Weble 비동기 STT 결과 응답 모델이다. / Weble async STT result response model.
 *
 * <p>
 * 호출자/맥락: `WebleSttAsyncPollResponse.result`로부터 변환될 때 사용한다.
 * Weble async API의 실제 응답 구조와 일치한다.
 *
 * <p>
 * 데이터 흐름: Weble JSON -> WebleSttAsyncPollResponse -> WebleSttAsyncResult -> SttResultDto
 *
 * <p>
 * 아주 친절한 설명: Weble async API는 sync API와 다른 구조를 반환한다.
 * text/segments/speakers가 최상위에 있어 별도 모델이 필요하다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttAsyncResult {

    private Boolean success;

    private String message;

    private String text;

    private String language;

    @JsonProperty("language_confidence")
    private Double languageConfidence;

    private Double duration;

    private List<WebleSttSegment> segments;

    @JsonProperty("num_speakers")
    private Integer numSpeakers;

    private List<WebleSttSpeaker> speakers;

    private Object summary;

    @JsonProperty("processing_time")
    private Double processingTime;

    @JsonProperty("model_info")
    private WebleSttModelInfo modelInfo;

    private Double timestamp;

    /**
     * 모델 정보를 담는 내부 클래스
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WebleSttModelInfo {
        private String model;
        private String device;
        @JsonProperty("compute_type")
        private String computeType;
    }
}
