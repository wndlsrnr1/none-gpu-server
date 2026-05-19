package meetings.session.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.storage.entity.File;

import java.time.LocalDateTime;

/**
 * 세션 녹음 정보 및 오디오 파일 경로를 관리하는 엔티티.
 *
 * <p>
 * 맥락: 세션 도메인 내에서 녹음 시간, 상태, 관련 오디오 파일 정보를 저장하며, 세션 엔티티와 1:1 관계를 맺음.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>녹음 시작, 재개, 일시정지, 중지 시간 기록</li>
 *   <li>누적 녹음 시간(ms) 계산 및 최종 녹음 시간(sec) 계산</li>
 *   <li>녹음된 오디오 파일(File 엔티티)과의 연관 관계 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: SessionService -> SessionRecording (상태 업데이트) -> DB 저장
 *
 * <p>
 * 부작용: 녹음 상태 변경 시 DB 내 녹음 메타데이터 갱신
 *
 * SessionRecording entity representing recording time information and audio
 * file path.
 * 
 * <p>
 * This entity stores recording-related metadata for a session, including
 * recording timestamps, duration calculations, and audio file path.
 * It uses the cumulative approach (Approach A) for pause/resume support,
 * where active duration is accumulated incrementally.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>recordingStartedAt: Initial recording start time</li>
 * <li>lastResumedAt: Last time recording was resumed (updated when entering
 * RECORDING state)</li>
 * <li>activeDurationMs: Cumulative active recording time in milliseconds</li>
 * <li>pausedAt: Current pause entry time</li>
 * <li>stoppedAt: Final stop time</li>
 * <li>durationSec: Final recording duration in seconds</li>
 * <li>file: Audio file reference (can be saved in real-time, not only at
 * completion)</li>
 * </ul>
 * 
 * <p>
 * Relationship:
 * <ul>
 * <li>One-to-one relationship with Session (Session is the owner)</li>
 * <li>Many-to-one relationship with File (audio file reference)</li>
 * </ul>
 */
@Entity
@Table(name = "session_recordings", indexes = {
        @Index(name = "idx_session_recording_session", columnList = "session_id"),
        @Index(name = "idx_session_recording_file", columnList = "file_id"),
        @Index(name = "idx_session_recording_stream_file", columnList = "stream_file_id")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SessionRecording {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, unique = true)
    private Session session;

    /**
     * Initial recording start time.
     * 
     * <p>
     * Set when the session first enters RECORDING state.
     * This field is optional and may be null if recording hasn't started yet.
     */
    @Column(name = "recording_started_at")
    private LocalDateTime recordingStartedAt;

    /**
     * Last time recording was resumed.
     * 
     * <p>
     * Updated each time the session enters RECORDING state (from PAUSED or initial
     * start).
     * Used to calculate active duration when pausing or stopping.
     * This field is nullable and may be null when not recording.
     */
    @Column(name = "last_resumed_at")
    private LocalDateTime lastResumedAt;

    /**
     * Cumulative active recording time in milliseconds.
     * 
     * <p>
     * This value accumulates the actual recording time, excluding paused periods.
     * Updated when transitioning from RECORDING to PAUSED or STOPPED.
     * Default value is 0.
     */
    @Column(name = "active_duration_ms")
    private Long activeDurationMs = 0L;

    /**
     * Current pause entry time.
     * 
     * <p>
     * Set when the session enters PAUSED state.
     * Cleared (set to null) when resuming recording.
     * This field is nullable and may be null when not paused.
     */
    @Column(name = "paused_at")
    private LocalDateTime pausedAt;

    /**
     * Final stop time.
     * 
     * <p>
     * Set when the session enters STOPPED state.
     * This field is nullable and may be null if recording hasn't stopped yet.
     */
    @Column(name = "stopped_at")
    private LocalDateTime stoppedAt;

    /**
     * Final recording duration in seconds.
     * 
     * <p>
     * Calculated as {@code ceil(activeDurationMs / 1000)} when recording stops.
     * This field is nullable and may be null if duration hasn't been calculated
     * yet.
     */
    @Column(name = "duration_sec")
    private Long durationSec;

    /**
     * Audio file reference.
     * 
     * <p>
     * Reference to the uploaded audio file. This field can be saved in real-time
     * during recording or upload, not only at completion state.
     * This field is nullable and may be null if audio file hasn't been uploaded
     * yet.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = true)
    private File file;

    /**
     * Recovery/backup stream source file reference.
     *
     * <p>
     * 이 필드는 기존 업로드 파일(file)과 별개로, 녹음 중 chunk를 실시간 백업한 stream source를 가리킨다.
     * recovery resume/convert는 이 필드를 1순위 source로 사용한다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stream_file_id", nullable = true)
    private File streamFile;

    @Column(name = "stream_prepared_at")
    private LocalDateTime streamPreparedAt;

    @Column(name = "stream_last_received_at")
    private LocalDateTime streamLastReceivedAt;

    @Column(name = "stream_completed_at")
    private LocalDateTime streamCompletedAt;

    @Column(name = "stream_chunk_count")
    private Long streamChunkCount;

    @Builder
    public SessionRecording(Session session, LocalDateTime recordingStartedAt,
            LocalDateTime lastResumedAt, Long activeDurationMs, LocalDateTime pausedAt,
            LocalDateTime stoppedAt, Long durationSec, File file, File streamFile,
            LocalDateTime streamPreparedAt, LocalDateTime streamLastReceivedAt,
            LocalDateTime streamCompletedAt, Long streamChunkCount) {
        this.session = session;
        this.recordingStartedAt = recordingStartedAt;
        this.lastResumedAt = lastResumedAt;
        this.activeDurationMs = activeDurationMs != null ? activeDurationMs : 0L;
        this.pausedAt = pausedAt;
        this.stoppedAt = stoppedAt;
        this.durationSec = durationSec;
        this.file = file;
        this.streamFile = streamFile;
        this.streamPreparedAt = streamPreparedAt;
        this.streamLastReceivedAt = streamLastReceivedAt;
        this.streamCompletedAt = streamCompletedAt;
        this.streamChunkCount = streamChunkCount != null ? streamChunkCount : 0L;
    }

    /**
     * Sets the ID of the session recording.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the recording ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Recording ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the session this recording belongs to.
     * 
     * @param session Session to set (must not be null)
     */
    public void setSession(Session session) {
        this.session = session;
    }

    /**
     * Sets the initial recording start time.
     * 
     * @param recordingStartedAt Recording start time to set (may be null)
     */
    public void setRecordingStartedAt(LocalDateTime recordingStartedAt) {
        this.recordingStartedAt = recordingStartedAt;
    }

    /**
     * Sets the last time recording was resumed.
     * 
     * @param lastResumedAt Last resumed time to set (may be null)
     */
    public void setLastResumedAt(LocalDateTime lastResumedAt) {
        this.lastResumedAt = lastResumedAt;
    }

    /**
     * Sets the cumulative active recording time in milliseconds.
     * 
     * @param activeDurationMs Active duration in milliseconds to set (may be null)
     */
    public void setActiveDurationMs(Long activeDurationMs) {
        this.activeDurationMs = activeDurationMs != null ? activeDurationMs : 0L;
    }

    /**
     * Sets the current pause entry time.
     * 
     * @param pausedAt Pause time to set (may be null)
     */
    public void setPausedAt(LocalDateTime pausedAt) {
        this.pausedAt = pausedAt;
    }

    /**
     * Sets the final stop time.
     * 
     * @param stoppedAt Stop time to set (may be null)
     */
    public void setStoppedAt(LocalDateTime stoppedAt) {
        this.stoppedAt = stoppedAt;
    }

    /**
     * Sets the final recording duration in seconds.
     * 
     * @param durationSec Duration in seconds to set (may be null)
     */
    public void setDurationSec(Long durationSec) {
        this.durationSec = durationSec;
    }

    /**
     * Sets the audio file reference.
     * 
     * @param file Audio file to set (may be null)
     */
    public void setFile(File file) {
        this.file = file;
    }

    public void setStreamFile(File streamFile) {
        this.streamFile = streamFile;
    }

    public void setStreamPreparedAt(LocalDateTime streamPreparedAt) {
        this.streamPreparedAt = streamPreparedAt;
    }

    public void setStreamLastReceivedAt(LocalDateTime streamLastReceivedAt) {
        this.streamLastReceivedAt = streamLastReceivedAt;
    }

    public void setStreamCompletedAt(LocalDateTime streamCompletedAt) {
        this.streamCompletedAt = streamCompletedAt;
    }

    public void setStreamChunkCount(Long streamChunkCount) {
        this.streamChunkCount = streamChunkCount != null ? streamChunkCount : 0L;
    }
}
