package meetings.stt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * SttSegment entity representing a single transcription segment.
 * 
 * <p>
 * This entity stores individual segments of transcribed text with timing
 * information
 * and speaker identification. It belongs to a SessionStt entity.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>SessionStt-based: Each segment belongs to exactly one SessionStt</li>
 * <li>Timing information: Contains start and end times for the segment</li>
 * <li>Speaker identification: Contains speaker identifier for the segment</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>sessionStt: SessionStt that this segment belongs to (required)</li>
 * <li>segmentId: Original segment ID from STT provider (for reference)</li>
 * <li>start: Start time of the segment in seconds</li>
 * <li>end: End time of the segment in seconds</li>
 * <li>text: Transcribed text for this segment</li>
 * <li>speaker: Speaker identifier for this segment</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with SessionStt (required, session STT this segment belongs
 * to)</li>
 * </ul>
 */
@Entity
@Table(name = "stt_segments", indexes = {
        @Index(name = "idx_stt_segment_session_stt", columnList = "session_stt_id"),
        @Index(name = "idx_stt_segment_segment_id", columnList = "segment_id")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SttSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * SessionStt that this segment belongs to.
     * 
     * <p>
     * This field is required and cannot be null.
     * Many-to-one relationship with SessionStt.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_stt_id", nullable = false)
    private SessionStt sessionStt;

    /**
     * Original segment ID from STT provider.
     * 
     * <p>
     * This field stores the original segment ID returned by the STT provider.
     * Used for reference and debugging purposes.
     */
    @Column(name = "segment_id", nullable = true)
    private Integer segmentId;

    /**
     * Start time of the segment in seconds.
     * 
     * <p>
     * This field stores when the segment starts in the audio file.
     */
    @Column(nullable = true)
    private Double start;

    /**
     * End time of the segment in seconds.
     * 
     * <p>
     * This field stores when the segment ends in the audio file.
     */
    @Column(name = "end_time", nullable = true)
    private Double end;

    /**
     * Transcribed text for this segment.
     * 
     * <p>
     * This field stores the transcribed text for this segment.
     * The content can be long, so it uses TEXT column type.
     */
    @Column(nullable = true, columnDefinition = "TEXT")
    private String text;

    /**
     * Speaker identifier for this segment.
     * 
     * <p>
     * This field stores the speaker identifier (e.g., "Unknown", "Speaker 1", etc.)
     * for this segment.
     */
    @Column(nullable = true, length = 100)
    private String speaker;

    @Builder
    public SttSegment(SessionStt sessionStt, Integer segmentId, Double start, Double end, String text, String speaker) {
        this.sessionStt = sessionStt;
        this.segmentId = segmentId;
        this.start = start;
        this.end = end;
        this.text = text;
        this.speaker = speaker;
    }

    /**
     * Sets the ID of the segment.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the segment ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Segment ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the session STT that this segment belongs to.
     * 
     * @param sessionStt SessionStt to set (must not be null)
     */
    public void setSessionStt(SessionStt sessionStt) {
        this.sessionStt = sessionStt;
    }

    /**
     * Sets the original segment ID from STT provider.
     * 
     * @param segmentId Segment ID to set (may be null)
     */
    public void setSegmentId(Integer segmentId) {
        this.segmentId = segmentId;
    }

    /**
     * Sets the start time of the segment in seconds.
     * 
     * @param start Start time to set (may be null)
     */
    public void setStart(Double start) {
        this.start = start;
    }

    /**
     * Sets the end time of the segment in seconds.
     * 
     * @param end End time to set (may be null)
     */
    public void setEnd(Double end) {
        this.end = end;
    }

    /**
     * Sets the transcribed text for this segment.
     * 
     * @param text Transcribed text to set (may be null)
     */
    public void setText(String text) {
        this.text = text;
    }

    /**
     * Sets the speaker identifier for this segment.
     * 
     * @param speaker Speaker identifier to set (may be null)
     */
    public void setSpeaker(String speaker) {
        this.speaker = speaker;
    }
}
