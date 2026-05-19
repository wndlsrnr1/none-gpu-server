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
 * SttSpeaker entity representing speaker information in STT conversion results.
 * 
 * <p>
 * This entity stores aggregated speaker information including total speaking time,
 * segment count, and word count. It belongs to a SessionStt entity.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>SessionStt-based: Each speaker belongs to exactly one SessionStt</li>
 * <li>Aggregated statistics: Contains aggregated statistics for each speaker</li>
 * <li>Speaker identification: Contains speaker identifier</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>sessionStt: SessionStt that this speaker belongs to (required)</li>
 * <li>speakerId: Speaker identifier (e.g., "Unknown", "Speaker 1", etc.)</li>
 * <li>totalTime: Total speaking time in seconds</li>
 * <li>segmentCount: Number of segments spoken by this speaker</li>
 * <li>wordCount: Total number of words spoken by this speaker</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with SessionStt (required, session STT this speaker belongs to)</li>
 * </ul>
 */
@Entity
@Table(name = "stt_speakers", indexes = {
        @Index(name = "idx_stt_speaker_session_stt", columnList = "session_stt_id"),
        @Index(name = "idx_stt_speaker_speaker_id", columnList = "speaker_id")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SttSpeaker {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * SessionStt that this speaker belongs to.
     * 
     * <p>
     * This field is required and cannot be null.
     * Many-to-one relationship with SessionStt.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_stt_id", nullable = false)
    private SessionStt sessionStt;

    /**
     * Speaker identifier.
     * 
     * <p>
     * This field stores the speaker identifier (e.g., "Unknown", "Speaker 1", etc.)
     * returned by the STT provider.
     */
    @Column(name = "speaker_id", nullable = true, length = 100)
    private String speakerId;

    /**
     * Total speaking time in seconds.
     * 
     * <p>
     * This field stores the total time this speaker spoke during the audio.
     */
    @Column(name = "total_time", nullable = true)
    private Double totalTime;

    /**
     * Number of segments spoken by this speaker.
     * 
     * <p>
     * This field stores the count of segments attributed to this speaker.
     */
    @Column(name = "segment_count", nullable = true)
    private Integer segmentCount;

    /**
     * Total number of words spoken by this speaker.
     * 
     * <p>
     * This field stores the total word count for this speaker.
     */
    @Column(name = "word_count", nullable = true)
    private Integer wordCount;

    @Builder
    public SttSpeaker(SessionStt sessionStt, String speakerId, Double totalTime, Integer segmentCount, Integer wordCount) {
        this.sessionStt = sessionStt;
        this.speakerId = speakerId;
        this.totalTime = totalTime;
        this.segmentCount = segmentCount;
        this.wordCount = wordCount;
    }

    /**
     * Sets the ID of the speaker.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the speaker ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Speaker ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the session STT that this speaker belongs to.
     * 
     * @param sessionStt SessionStt to set (must not be null)
     */
    public void setSessionStt(SessionStt sessionStt) {
        this.sessionStt = sessionStt;
    }

    /**
     * Sets the speaker identifier.
     * 
     * @param speakerId Speaker identifier to set (may be null)
     */
    public void setSpeakerId(String speakerId) {
        this.speakerId = speakerId;
    }

    /**
     * Sets the total speaking time in seconds.
     * 
     * @param totalTime Total time to set (may be null)
     */
    public void setTotalTime(Double totalTime) {
        this.totalTime = totalTime;
    }

    /**
     * Sets the number of segments spoken by this speaker.
     * 
     * @param segmentCount Segment count to set (may be null)
     */
    public void setSegmentCount(Integer segmentCount) {
        this.segmentCount = segmentCount;
    }

    /**
     * Sets the total number of words spoken by this speaker.
     * 
     * @param wordCount Word count to set (may be null)
     */
    public void setWordCount(Integer wordCount) {
        this.wordCount = wordCount;
    }
}
