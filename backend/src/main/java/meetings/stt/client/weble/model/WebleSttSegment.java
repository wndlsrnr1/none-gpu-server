package meetings.stt.client.weble.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing a single transcription segment from Weble STT API.
 * 
 * <p>
 * This DTO matches the segment structure in Weble STT API response.
 * It is used within the Weble client layer to parse segment data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttSegment {

    /**
     * Segment ID.
     */
    private Integer id;

    /**
     * Start time of the segment in seconds.
     */
    private Double start;

    /**
     * End time of the segment in seconds.
     */
    private Double end;

    /**
     * Transcribed text for this segment.
     */
    private String text;

    /**
     * Speaker identifier for this segment.
     */
    private String speaker;
}
