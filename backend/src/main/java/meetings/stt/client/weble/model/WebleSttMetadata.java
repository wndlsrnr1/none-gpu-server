package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing metadata from Weble STT API response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttMetadata {

    /**
     * Audio duration in seconds.
     */
    private Double duration;

    /**
     * Timestamp of the response.
     */
    private Double timestamp;

    /**
     * Processing time in seconds.
     */
    @JsonProperty("processing_time")
    private Double processingTime;

    /**
     * Indicates whether the STT conversion was successful.
     */
    private Boolean success;

    /**
     * Response message from the API.
     */
    private String message;

    /**
     * Detected language code (e.g., "ko", "en").
     */
    private String language;

    /**
     * Confidence score for language detection (0.0 to 1.0).
     */
    @JsonProperty("language_confidence")
    private Double languageConfidence;

    /**
     * Model information used for transcription.
     */
    @JsonProperty("model_info")
    private WebleModelInfo modelInfo;
}
