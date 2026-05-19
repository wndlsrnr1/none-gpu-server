package meetings.minutes.entity;

import com.fasterxml.jackson.databind.JsonNode;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.User;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.session.entity.Session;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 생성된 회의록 문서를 나타내는 엔티티.
 *
 * <p>
 * 맥락: AI 프로세싱을 통해 도출된 요약 정보, 결정 사항, 참석자 명단 등을 통합하여 저장한다.
 * 서비스 계층에서 AI 생성 결과를 기반으로 이 객체를 생성하며, 사용자는 이를 조회하거나 수정할 수 있다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>회의 제목, 요약, 전체 본문(transcript) 보관</li>
 *   <li>참석자 및 이메일 수신자 명단 관리 (JSON 형식)</li>
 *   <li>회의 개요 및 합의된 결정 사항(decisions) 관리</li>
 *   <li>회의 일시, 부서 정보, 사용 템플릿 명칭 등 메타데이터 유지</li>
 *   <li>관련 일정(MinutesSchedule)과의 연관 관계 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: MinutesAiService -> Minutes (생성) -> DB -> Controller (조회/수정)
 *
 * <p>
 * 부작용: JPA Auditing 기록, 일정 추가 시 소유권/부서 정보 자동 전파
 */
@Entity
@Table(name = "minutes", indexes = {
        @Index(name = "idx_minutes_session", columnList = "session_id"),
        @Index(name = "idx_minutes_meeting_at", columnList = "meeting_at"),

        @Index(name = "idx_minutes_created_by", columnList = "created_by")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Minutes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private Session session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "participants_json", nullable = true, columnDefinition = "JSON")
    private List<String> participantsJson = new ArrayList<>();

    @Column(nullable = true, length = 500)
    private String title;

    @Column(nullable = true, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "full_content", nullable = true, columnDefinition = "LONGTEXT")
    private String fullContent;

    @Column(name = "meeting_at", nullable = true)
    private LocalDateTime meetingAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "email_recipients_json", nullable = true, columnDefinition = "JSON")
    private List<String> emailRecipientsJson = new ArrayList<>();

    @Column(name = "template_name", nullable = true, length = 255)
    private String templateName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "additional_fields_json", nullable = true, columnDefinition = "JSON")
    private JsonNode additionalFieldsJson;

    /** Department name copied from template */
    @Column(name = "department_name", nullable = true, length = 255)
    private String departmentName;

    /** Logo position copied from template */
    @Column(name = "log_position", nullable = true, length = 50)
    private String logPosition;

    @Column(name = "company_header_center_text", nullable = true, length = 255)
    private String companyHeaderCenterText;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_separator_style", nullable = false, length = 20)
    private DocumentSeparatorStyle documentSeparatorStyle = DocumentSeparatorStyle.SOLID;

    /** Logo file ID copied from template */
    @Column(name = "logo_file_id", nullable = true)
    private Long logoFileId;

    /** Author name (from logged-in user) */
    @Column(name = "author", nullable = true, length = 255)
    private String author;

    /** Meeting overview section */
    @Column(name = "meeting_overview", nullable = true, columnDefinition = "TEXT")
    private String meetingOverview;

    @Column(name = "meeting_content", nullable = true, columnDefinition = "TEXT")
    private String meetingContent;

    @Column(name = "remarks", nullable = true, columnDefinition = "TEXT")
    private String remarks;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "section_orders", nullable = true, columnDefinition = "JSON")
    private List<String> sectionOrders = new ArrayList<>();

    /** Decisions made during the meeting (합의된 사항) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "decisions_json", nullable = true, columnDefinition = "JSON")
    private List<String> decisionsJson = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "minutes", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MinutesSchedule> schedules = new ArrayList<>();

    @Builder
    public Minutes(Session session, User createdBy, List<String> participantsJson, String title,
            String summary, String fullContent, LocalDateTime meetingAt, List<String> emailRecipientsJson,
            String templateName, JsonNode additionalFieldsJson, String departmentName, String logPosition,
            String companyHeaderCenterText, DocumentSeparatorStyle documentSeparatorStyle,
            String author, String meetingOverview, String meetingContent, String remarks, List<String> sectionOrders,
            List<String> decisionsJson) {
        this.session = session;
        this.createdBy = createdBy;
        this.participantsJson = participantsJson != null ? participantsJson : new ArrayList<>();
        this.title = title;
        this.summary = summary;
        this.fullContent = fullContent;
        this.meetingAt = meetingAt;
        this.emailRecipientsJson = emailRecipientsJson != null ? emailRecipientsJson : new ArrayList<>();
        this.templateName = templateName;
        this.additionalFieldsJson = additionalFieldsJson;
        this.departmentName = departmentName;
        this.logPosition = logPosition;
        this.companyHeaderCenterText = normalizeHeaderText(companyHeaderCenterText);
        this.documentSeparatorStyle = documentSeparatorStyle != null ? documentSeparatorStyle : DocumentSeparatorStyle.SOLID;
        this.author = author;
        this.meetingOverview = meetingOverview;
        this.meetingContent = meetingContent;
        this.remarks = remarks;
        this.sectionOrders = sectionOrders != null ? sectionOrders : new ArrayList<>();
        this.decisionsJson = decisionsJson != null ? decisionsJson : new ArrayList<>();
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSession(Session session) {
        this.session = session;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public void setParticipantsJson(List<String> participantsJson) {
        this.participantsJson = participantsJson;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public void setFullContent(String fullContent) {
        this.fullContent = fullContent;
    }

    public void setMeetingAt(LocalDateTime meetingAt) {
        this.meetingAt = meetingAt;
    }

    public void setEmailRecipientsJson(List<String> emailRecipientsJson) {
        this.emailRecipientsJson = emailRecipientsJson;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }

    public void setAdditionalFieldsJson(JsonNode additionalFieldsJson) {
        this.additionalFieldsJson = additionalFieldsJson;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public void setLogPosition(String logPosition) {
        this.logPosition = logPosition;
    }

    public void setCompanyHeaderCenterText(String companyHeaderCenterText) {
        this.companyHeaderCenterText = normalizeHeaderText(companyHeaderCenterText);
    }

    public void setDocumentSeparatorStyle(DocumentSeparatorStyle documentSeparatorStyle) {
        this.documentSeparatorStyle = documentSeparatorStyle != null ? documentSeparatorStyle : DocumentSeparatorStyle.SOLID;
    }

    public void setLogoFileId(Long logoFileId) {
        this.logoFileId = logoFileId;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public void setMeetingOverview(String meetingOverview) {
        this.meetingOverview = meetingOverview;
    }

    public void setMeetingContent(String meetingContent) {
        this.meetingContent = meetingContent;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public void setSectionOrders(List<String> sectionOrders) {
        this.sectionOrders = sectionOrders != null ? sectionOrders : new ArrayList<>();
    }

    public void setDecisionsJson(List<String> decisionsJson) {
        this.decisionsJson = decisionsJson;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setSchedules(List<MinutesSchedule> schedules) {
        this.schedules = schedules;
    }

    private static String normalizeHeaderText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * Adds a schedule to the minutes.
     * Manages the bidirectional relationship.
     * Automatically sets company and department from session.
     * 
     * @param schedule The schedule to add.
     */
    public void addSchedule(MinutesSchedule schedule) {
        this.schedules.add(schedule);
        schedule.setMinutes(this);
        
        // Automatically set company and department from session
        if (this.session != null) {
            schedule.setCompany(this.session.getCompany());
            schedule.setDepartment(this.session.getDepartment());
        }
    }

    /**
     * Creates a new Minutes entity.
     * 
     * <p>
     * Encapsulates the logic for creating minutes.
     * Handles default title generation if not provided.
     */
    public static Minutes create(
            Session session,
            User createdBy,
            String transcript,
            String templateName,
            String title,
            String summary,
            List<String> participants,
            LocalDateTime meetingDateTime) {

        String defaultTitle = "Meeting Minutes - "
                + meetingDateTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String finalTitle = title != null ? title : defaultTitle;

        return Minutes.builder()
                .session(session)
                .createdBy(createdBy)
                .fullContent(transcript)
                .summary(summary)
                .templateName(templateName)
                .title(finalTitle)
                .meetingAt(meetingDateTime)
                .participantsJson(participants != null ? participants : new ArrayList<>())
                .build();
    }
}
