package meetings.minutes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 회의록 본문에서 추출된 일정을 나타내는 엔티티.
 * 
 * <p>
 * 맥락: 회의 중 언급된 실행 항목(Action Item)이나 약속된 일정을 저장한다. 
 * AI 모델이 발화 내용을 분석하여 일정명, 담당자, 마감 기한 등을 추출하면 이 엔티티로 저장된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정명, 마감 기한(dueAt), 담당자(assignee) 정보 보관</li>
 *   <li>일정의 근거가 된 원문 발화 내용(originText) 및 화자(speaker) 정보 보관</li>
 *   <li>회의록 연결 일정뿐만 아니라 수동으로 생성된 독립 일정 관리</li>
 *   <li>회사 및 부서 정보를 통한 소유권 및 필터링 지원</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: MinutesAiService (추출) -> MinutesSchedule (생성) -> DB -> CalendarService (조회)
 * 
 * <p>
 * 부작용: 생성 시 JPA Auditing 기록
 */
@Entity
@Table(name = "minutes_schedules", indexes = {
        @Index(name = "idx_minutes_schedule_minutes", columnList = "minutes_id"),
        @Index(name = "idx_minutes_schedule_due_at", columnList = "due_at"),
        @Index(name = "idx_minutes_schedule_company", columnList = "company_id"),
        @Index(name = "idx_minutes_schedule_department", columnList = "department_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MinutesSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Minutes entity this schedule belongs to.
     * 
     * <p>
     * This field is optional and may be null for independent schedules.
     * For schedules created from meeting minutes, this field is set.
     * For independent schedules created manually, this field is null.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "minutes_id", nullable = true)
    private Minutes minutes;

    /**
     * Company that owns this schedule.
     * 
     * <p>
     * This field is required and cannot be null.
     * For schedules linked to minutes, company ownership is derived from
     * Minutes → Session → Company.
     * For independent schedules (minutes is null), this field directly
     * stores the company ownership for validation purposes.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    /**
     * Department this schedule belongs to.
     * 
     * <p>
     * This field is optional and may be null.
     * For schedules linked to minutes, department is derived from
     * Minutes → Session → Department.
     * For independent schedules (minutes is null), this field can be
     * set directly for filtering purposes.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "department_id", nullable = true)
    private Department department;

    /**
     * Schedule name or description.
     * 
     * <p>
     * This field stores the name or brief description of the schedule.
     * Example: "Review Q3 report", "Send follow-up email"
     */
    @Column(nullable = true, length = 255)
    private String name;

    /**
     * Due date and time for the schedule.
     * 
     * <p>
     * This field stores when the schedule item should be completed.
     */
    @Column(name = "due_at", nullable = true)
    private LocalDateTime dueAt;

    /**
     * Original utterance text that mentioned this schedule.
     * 
     * <p>
     * This field stores the exact text from the meeting transcript that
     * referenced this schedule item.
     */
    @Column(name = "origin_text", nullable = true, columnDefinition = "TEXT")
    private String originText;

    /**
     * Date and time when the utterance was made.
     * 
     * <p>
     * This field stores when during the meeting the schedule was mentioned.
     */
    @Column(name = "uttered_at", nullable = true)
    private LocalDateTime utteredAt;

    /**
     * Person who made the utterance.
     * 
     * <p>
     * This field stores the speaker's name or identifier.
     * Can be a simple string or a combination of user_id and name.
     */
    @Column(nullable = true, length = 255)
    private String speaker;

    /**
     * Raw original text.
     * 
     * <p>
     * This field stores the unprocessed original text from the meeting transcript.
     * The content can be long, so it uses TEXT column type.
     */
    @Column(name = "raw_text", nullable = true, columnDefinition = "TEXT")
    private String rawText;

    /**
     * Processed/refined text.
     * 
     * <p>
     * This field stores the processed or refined version of the text,
     * after cleaning or formatting. The content can be long, so it uses TEXT column
     * type.
     */
    @Column(name = "refined_text", nullable = true, columnDefinition = "TEXT")
    private String refinedText;

    /**
     * Time when the schedule was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Person responsible for executing the schedule.
     * 
     * <p>
     * This field stores the name of the person assigned to complete the task.
     * Distinct from the speaker who mentioned it.
     */
    @Column(nullable = true, length = 255)
    private String assignee;

    @Builder
    public MinutesSchedule(Minutes minutes, Company company, Department department, String name,
            LocalDateTime dueAt, String originText, LocalDateTime utteredAt, String speaker, String assignee,
            String rawText, String refinedText) {
        this.minutes = minutes;
        this.company = company;
        this.department = department;
        this.name = name;
        this.dueAt = dueAt;
        this.originText = originText;
        this.utteredAt = utteredAt;
        this.speaker = speaker;
        this.assignee = assignee;
        this.rawText = rawText;
        this.refinedText = refinedText;
    }

    /**
     * Sets the ID of the schedule.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the schedule ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Schedule ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the minutes entity this schedule belongs to.
     * 
     * @param minutes Minutes entity to set (may be null for independent schedules)
     */
    public void setMinutes(Minutes minutes) {
        this.minutes = minutes;
    }

    /**
     * Sets the company that owns this schedule.
     * 
     * @param company Company entity to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the department this schedule belongs to.
     * 
     * @param department Department entity to set (may be null)
     */
    public void setDepartment(Department department) {
        this.department = department;
    }

    /**
     * Sets the schedule name or description.
     * 
     * @param name Schedule name to set (may be null)
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets the due date and time for the schedule.
     * 
     * @param dueAt Due date/time to set (may be null)
     */
    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }

    /**
     * Sets the original utterance text.
     * 
     * @param originText Original utterance text to set (may be null)
     */
    public void setOriginText(String originText) {
        this.originText = originText;
    }

    /**
     * Sets the date and time when the utterance was made.
     * 
     * @param utteredAt Utterance date/time to set (may be null)
     */
    public void setUtteredAt(LocalDateTime utteredAt) {
        this.utteredAt = utteredAt;
    }

    /**
     * Sets the speaker who made the utterance.
     * 
     * @param speaker Speaker name or identifier to set (may be null)
     */
    public void setSpeaker(String speaker) {
        this.speaker = speaker;
    }

    /**
     * Sets the assignee responsible for the schedule.
     * 
     * @param assignee Assignee name to set (may be null)
     */
    public void setAssignee(String assignee) {
        this.assignee = assignee;
    }

    /**
     * Sets the raw original text.
     * 
     * @param rawText Raw text to set (may be null)
     */
    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    /**
     * Sets the processed/refined text.
     * 
     * @param refinedText Refined text to set (may be null)
     */
    public void setRefinedText(String refinedText) {
        this.refinedText = refinedText;
    }

    /**
     * Sets the creation timestamp of the schedule.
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
}
