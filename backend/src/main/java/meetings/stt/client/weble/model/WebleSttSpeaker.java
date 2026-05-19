package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing speaker information from Weble STT API.
 * 
 * <p>
 * This DTO matches the speaker structure in Weble STT API response.
 * It is used within the Weble client layer to parse speaker data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttSpeaker {

    /**
     * Speaker identifier (e.g., "Unknown", "Speaker 1", etc.).
     */
    @JsonProperty("speaker_id")
    private String speakerId;

    /**
     * Total speaking time in seconds.
     */
    @JsonProperty("total_time")
    private Double totalTime;

    /**
     * Number of segments spoken by this speaker.
     */
    @JsonProperty("segment_count")
    private Integer segmentCount;

    /**
     * Total number of words spoken by this speaker.
     */
    @JsonProperty("word_count")
    private Integer wordCount;
}
