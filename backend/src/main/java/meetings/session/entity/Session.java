package meetings.session.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.User;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 녹음 세션 전체를 대표하는 루트 엔티티 (SSoT).
 *
 * <p>
 * 맥락: 세션 도메인의 중심 엔티티로, 모든 관련 데이터(녹음, 처리, 결과물)를 묶는 식별자 역할을 수행.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션의 소유주(Company), 생성자(User), 부서(Department) 관리</li>
 *   <li>세션의 전체 상태(SessionStatus) 제어</li>
 *   <li>녹음 정보(SessionRecording) 및 처리 정보(SessionProcessing)와의 1:1 연관 관계 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> SessionService -> Session 엔티티 생성/수정 -> DB 저장
 *
 * <p>
 * 부작용: 세션 삭제 시 관련 녹음 및 처리 정보 연쇄 삭제 (Cascade)
 *
 * Session entity representing a recording session.
 * 
 * <p>
 * This entity is the Single Source of Truth (SSoT) for a recording session.
 * It serves as a container/tracking key that groups all related work
 * (minutes, reports, email logs, processing logs, download/export history)
 * under a single session ID.
 * 
 * <p>
 * A session is an independent unit and the minimum unit in this service.
 * It represents not just "one recording" but all subsequent work
 * (recording, processing, result generation) tied together.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>SSoT: All related entities reference this session via session_id
 * (FK)</li>
 * <li>Concurrency safety: All controls (stop, resume, upload, process) operate
 * at session level, not account level</li>
 * <li>Immediate session ID issuance: Session is created first with TEMP_CREATED
 * status to secure control key</li>
 * <li>State machine: Session progresses through defined states from creation
 * to completion or failure</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>company: Company that owns this session (required)</li>
 * <li>createdBy: User who created this session (required)</li>
 * <li>department: Department this session belongs to (nullable, can be set
 * later)</li>
 * <li>status: Current session state (TEMP_CREATED, RECORDING, PAUSED,
 * etc.)</li>
 * <li>recording: Recording time information and audio file path
 * (one-to-one)</li>
 * <li>processing: Processing job and error information (one-to-one)</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with Company (required, owner of the session)</li>
 * <li>Many-to-one with User (required, creator of the session)</li>
 * <li>Many-to-one with Department (optional)</li>
 * <li>One-to-one with SessionRecording (cascade delete)</li>
 * <li>One-to-one with SessionProcessing (cascade delete)</li>
 * </ul>
 */
@Entity
@Table(name = "sessions", indexes = {
        @Index(name = "idx_session_company", columnList = "company_id"),
        @Index(name = "idx_session_created_by", columnList = "created_by"),
        @Index(name = "idx_session_department", columnList = "department_id"),
        @Index(name = "idx_session_status", columnList = "status"),
        @Index(name = "idx_session_created", columnList = "created_at")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Company that owns this session.
     * 
     * <p>
     * This field is required and cannot be null.
     * All sessions must be associated with a company as the owner.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    /**
     * User who created this session.
     * 
     * <p>
     * This field is required and cannot be null.
     * Represents the user who created/initiated the session.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    /**
     * Department this session belongs to.
     * 
     * <p>
     * This field is optional and may be null.
     * It can be set later or used for filtering/querying purposes.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = true)
    private Department department;

    /**
     * Current session status.
     * 
     * <p>
     * Represents the current state in the session lifecycle.
     * Default value is TEMP_CREATED when a session is first created.
     * 
     * <p>
     * Status flow:
     * <ul>
     * <li>TEMP_CREATED → RECORDING → PAUSED → RECORDING → ... → STOPPED</li>
     * <li>STOPPED → UPLOAD_IN_PROGRESS → UPLOAD_COMPLETED</li>
     * <li>UPLOAD_COMPLETED → PROCESSING → COMPLETED</li>
     * <li>Any state → FAILED (on error)</li>
     * <li>Any state → CANCELLED (on cancellation)</li>
     * </ul>
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private SessionStatus status = SessionStatus.TEMP_CREATED;

    /**
     * Time when the session was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the session was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Recording time information and audio file path.
     * 
     * <p>
     * One-to-one relationship with SessionRecording.
     * SessionRecording owns the foreign key (session_id).
     * When a session is deleted, its recording information is also deleted
     * (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToOne(mappedBy = "session", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private SessionRecording recording;

    /**
     * Processing job and error information.
     * 
     * <p>
     * One-to-one relationship with SessionProcessing.
     * SessionProcessing owns the foreign key (session_id).
     * When a session is deleted, its processing information is also deleted
     * (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToOne(mappedBy = "session", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private SessionProcessing processing;

    @Builder
    public Session(Company company, User createdBy, Department department, SessionStatus status,
            SessionRecording recording, SessionProcessing processing) {
        this.company = company;
        this.createdBy = createdBy;
        this.department = department;
        this.status = status != null ? status : SessionStatus.TEMP_CREATED;
        this.recording = recording;
        this.processing = processing;
    }

    /**
     * Sets the ID of the session.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the session ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Session ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the company that owns this session.
     * 
     * @param company Company to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the user who created this session.
     * 
     * @param createdBy User who created the session (must not be null)
     */
    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    /**
     * Sets the department this session belongs to.
     * 
     * @param department Department to set (may be null)
     */
    public void setDepartment(Department department) {
        this.department = department;
    }

    /**
     * Sets the current session status.
     * 
     * @param status Status to set (must not be null)
     */
    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    /**
     * Sets the creation timestamp of the session.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the creation time
     * when creating test data. In production, the timestamp is automatically set
     * by JPA Auditing when the entity is first saved.
     * 
     * @param createdAt Creation timestamp to set (may be null)
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Sets the last update timestamp of the session.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the update time
     * when creating test data. In production, the timestamp is automatically
     * updated by JPA Auditing when the entity is modified.
     * 
     * @param updatedAt Last update timestamp to set (may be null)
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Sets the recording information for this session.
     * 
     * @param recording SessionRecording to set (may be null)
     */
    public void setRecording(SessionRecording recording) {
        this.recording = recording;
    }

    /**
     * Sets the processing information for this session.
     * 
     * @param processing SessionProcessing to set (may be null)
     */
    public void setProcessing(SessionProcessing processing) {
        this.processing = processing;
    }
}
