package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing speaker information in STT conversion results.
 * 
 * <p>
 * This DTO is used to transfer speaker data between Client and Service layers.
 * It contains aggregated statistics for each speaker.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttSpeakerDto {

    /**
     * Speaker identifier (e.g., "Unknown", "Speaker 1", etc.).
     */
    private String speakerId;

    /**
     * Total speaking time in seconds.
     */
    private Double totalTime;

    /**
     * Number of segments spoken by this speaker.
     */
    private Integer segmentCount;

    /**
     * Total number of words spoken by this speaker.
     */
    private Integer wordCount;
}
