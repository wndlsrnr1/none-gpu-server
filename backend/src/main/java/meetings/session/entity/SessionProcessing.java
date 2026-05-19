package meetings.session.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 세션의 비동기 처리 작업 및 오류 정보를 관리하는 엔티티.
 *
 * <p>
 * 맥락: 세션 도메인 내에서 STT, 요약 등 비동기 작업의 진행 상태(Job ID) 및 발생한 오류 정보를 저장.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비동기 처리 작업 ID(processingJobId) 추적</li>
 *   <li>처리 실패 시 오류 코드 및 메시지 기록</li>
 *   <li>세션 취소 시 사유 저장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Worker/STT Service -> SessionProcessing (결과 기록) -> DB 저장
 *
 * <p>
 * 부작용: 비동기 작업 상태 및 오류 정보 DB 갱신
 *
 * SessionProcessing entity representing processing job and error information.
 * 
 * <p>
 * This entity stores processing-related metadata for a session, including
 * asynchronous job tracking, error codes, error messages, and cancellation reasons.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>processingJobId: Asynchronous processing job tracking key (used in PROCESSING state)</li>
 * <li>errorCode: Error code (used in FAILED state)</li>
 * <li>errorMessage: Error message (used in FAILED state)</li>
 * <li>cancelReason: Cancellation reason (used in CANCELLED state)</li>
 * </ul>
 * 
 * <p>
 * Relationship:
 * <ul>
 * <li>One-to-one relationship with Session (Session is the owner)</li>
 * </ul>
 */
@Entity
@Table(name = "session_processings", indexes = {
        @Index(name = "idx_session_processing_session", columnList = "session_id")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SessionProcessing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, unique = true)
    private Session session;

    /**
     * Asynchronous processing job tracking key.
     * 
     * <p>
     * Used to track long-running asynchronous tasks such as STT conversion,
     * summarization, and minutes generation.
     * This field is nullable and may be null if no processing job is running.
     */
    @Column(name = "processing_job_id", length = 255)
    private String processingJobId;

    /**
     * Error code.
     * 
     * <p>
     * Error code used when the session enters FAILED state.
     * This field is nullable and may be null if no error has occurred.
     */
    @Column(name = "error_code", length = 50)
    private String errorCode;

    /**
     * Error message.
     * 
     * <p>
     * Detailed error message used when the session enters FAILED state.
     * This field is nullable and may be null if no error has occurred.
     */
    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    /**
     * Cancellation reason.
     * 
     * <p>
     * Reason for cancellation when the session enters CANCELLED state.
     * This field is nullable and may be null if the session hasn't been cancelled.
     */
    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Builder
    public SessionProcessing(Session session, String processingJobId, String errorCode,
            String errorMessage, String cancelReason) {
        this.session = session;
        this.processingJobId = processingJobId;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.cancelReason = cancelReason;
    }

    /**
     * Sets the ID of the session processing.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the processing ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Processing ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the session this processing belongs to.
     * 
     * @param session Session to set (must not be null)
     */
    public void setSession(Session session) {
        this.session = session;
    }

    /**
     * Sets the asynchronous processing job tracking key.
     * 
     * @param processingJobId Processing job ID to set (may be null)
     */
    public void setProcessingJobId(String processingJobId) {
        this.processingJobId = processingJobId;
    }

    /**
     * Sets the error code.
     * 
     * @param errorCode Error code to set (may be null)
     */
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    /**
     * Sets the error message.
     * 
     * @param errorMessage Error message to set (may be null)
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Sets the cancellation reason.
     * 
     * @param cancelReason Cancellation reason to set (may be null)
     */
    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }
}

