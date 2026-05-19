package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing a single STT transcription segment.
 * 
 * <p>
 * This DTO is used to transfer segment data between Client and Service layers.
 * It contains timing information and transcribed text for a segment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttSegmentDto {

    /**
     * Original segment ID from STT provider.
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
