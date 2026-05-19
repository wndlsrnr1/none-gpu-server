package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing model information from Weble STT API.
 * 
 * <p>
 * This DTO matches the model_info structure in Weble STT API response.
 * It is used within the Weble client layer to parse model information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleModelInfo {

    /**
     * Model name used for transcription (e.g., "tiny", "base", "large-v3").
     */
    private String model;

    /**
     * Device used for processing (e.g., "cpu", "cuda").
     */
    private String device;

    /**
     * Compute type used (e.g., "int8", "float16", "float32").
     */
    @JsonProperty("compute_type")
    private String computeType;
}
