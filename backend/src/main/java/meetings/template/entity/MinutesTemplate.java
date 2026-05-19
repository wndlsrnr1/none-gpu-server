package meetings.template.entity;

import com.fasterxml.jackson.databind.JsonNode;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.storage.entity.File;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MinutesTemplate entity representing a meeting minutes template definition.
 * 
 * <p>
 * This entity stores the template configuration for generating meeting minutes.
 * A template defines which fields to include, logo position, email recipients,
 * and dynamic field schema.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>Company-level or department-level templates: A template can be shared
 * across a company (department_id is null) or specific to a department</li>
 * <li>Field inclusion toggles: Each standard field (author, participants,
 * title,
 * etc.) can be enabled/disabled via boolean flags</li>
 * <li>Dynamic fields: Additional custom fields can be defined in
 * fieldsSchemaJson</li>
 * <li>Logo positioning: Logo can be positioned at 6 different locations
 * (top/bottom
 * + left/center/right)</li>
 * </ul>
 * 
 * <p>
 * UI Section Mapping:
 * <ul>
 * <li>"회의 개요" (Meeting Overview): useMeetingOverview (Required field)
 * - Controls whether the meeting overview section is displayed.
 * - The section includes meeting date, time, location, and attendees.</li>
 * <li>"참석자" (Attendees): useParticipants (Required field)
 * - Controls whether the attendees section is displayed.</li>
 * <li>"주요 요약" (Key Summary): useSummary (Required field)
 * - Controls whether the key summary section is displayed.</li>
 * <li>"결정사항" (Decisions): useDecisions (Required field)
 * - Controls whether the decisions section is displayed.</li>
 * <li>"향후 일정" (Future Schedule): useFutureSchedule (Required field)
 * - Controls whether the future schedule section is displayed.</li>
 * </ul>
 * 
 * <p>
 * Additional fields (can be used individually or as detail fields within
 * sections):
 * <ul>
 * <li>useTitle: Title field</li>
 * <li>useMeetingDate: Meeting date/time field</li>
 * <li>useAuthor: Author field</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>company: Company that owns this template (required)</li>
 * <li>department: Department this template belongs to (nullable, null means
 * company-wide template)</li>
 * <li>name: Template name (should be unique within department scope)</li>
 * <li>description: Description or notes about the template (optional)</li>
 * <li>logPosition: Position of the logo in the generated document</li>
 * <li>emailRecipients: List of email addresses to receive meeting minutes</li>
 * <li>logoFile: Logo file (optional, references File entity)</li>
 * <li>use* fields: Boolean flags indicating which standard fields to
 * include</li>
 * <li>fieldsSchemaJson: JSON schema defining dynamic custom fields</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with Company (required, owner of the template)</li>
 * <li>Many-to-one with Department (optional, null for company-wide
 * templates)</li>
 * <li>Many-to-one with File (optional, logo file)</li>
 * </ul>
 */
@Entity
@Table(name = "minutes_templates", indexes = {
        @Index(name = "idx_template_company", columnList = "company_id"),
        @Index(name = "idx_template_department", columnList = "department_id"),
        @Index(name = "idx_template_name", columnList = "name"),
        @Index(name = "idx_template_logo_file", columnList = "logo_file_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_template_department_name", columnNames = { "department_id", "name" })
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MinutesTemplate {

    private static final String DEFAULT_PROMPT = "회의 전사 내용을 선택한 템플릿 구성에 맞춰 회의록 JSON으로 작성하십시오.";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Company that owns this template.
     * 
     * <p>
     * This field is required and cannot be null.
     * All templates must be associated with a company as the owner.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    /**
     * Department this template belongs to.
     * 
     * <p>
     * This field is optional and may be null.
     * When null, the template is a company-wide template available to all
     * departments.
     * When set, the template is specific to that department.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = true)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = true)
    private TemplateCategory category;

    /**
     * Template name.
     * 
     * <p>
     * This field should be unique within the department scope.
     * For company-wide templates (department_id is null), the name should be
     * unique within the company.
     */
    @Column(nullable = false, length = 255)
    private String name;

    /**
     * Description of the template.
     * 
     * <p>
     * This field stores a description or notes about the template.
     * It is optional and can be null.
     */
    @Column(nullable = true, length = 1000)
    private String description;

    /**
     * Template-level user prompt sent to the AI model.
     */
    @Column(name = "prompt", nullable = true, columnDefinition = "TEXT")
    private String prompt;

    /**
     * Position of the logo in the generated meeting minutes document.
     * 
     * <p>
     * This field determines where the company logo should be displayed.
     * Valid values are defined in the LogoPosition enum.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "log_position", nullable = false, length = 50)
    private LogoPosition logPosition;

    @Column(name = "company_header_center_text", nullable = true, length = 255)
    private String companyHeaderCenterText;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_separator_style", nullable = false, length = 20)
    private DocumentSeparatorStyle documentSeparatorStyle = DocumentSeparatorStyle.SOLID;

    /**
     * List of email addresses to receive meeting minutes.
     * 
     * <p>
     * This field stores a JSON array of email addresses.
     * Example: ["admin@example.com", "manager@example.com"]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "email_recipients", nullable = true, columnDefinition = "JSON")
    private List<String> emailRecipients = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "orders", nullable = true, columnDefinition = "JSON")
    private List<String> orders = new ArrayList<>();

    /**
     * Logo file.
     * 
     * <p>
     * This field references the File entity that stores the logo image file.
     * The logo file is optional and may be null if no logo is set.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "logo_file_id", nullable = true)
    private File logoFile;

    /**
     * Whether to include the meeting overview section in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "회의 개요" (Meeting Overview) - Required field
     * This field controls whether the meeting overview section is displayed.
     * The meeting overview section includes meeting date, time, location, and
     * attendees.
     */
    @Column(name = "use_meeting_overview", nullable = false)
    private Boolean useMeetingOverview = false;

    @Column(name = "use_meeting_content", nullable = false)
    private Boolean useMeetingContent = false;

    /**
     * Whether to include the author field in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "작성자" (Author)
     * This field can be used as an individual field or as a detail field within a
     * section.
     */
    @Column(name = "use_author", nullable = false)
    private Boolean useAuthor = false;

    /**
     * Whether to include the participants field in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "참석자" (Attendees) - Required field
     * This field controls whether the attendees section is displayed.
     * It is a required field for the attendees section.
     */
    @Column(name = "use_participants", nullable = false)
    private Boolean useParticipants = false;

    /**
     * Whether to include the title field in the meeting minutes.
     * 
     * <p>
     * This field can be used as an individual field or as a detail field
     * within the meeting overview section.
     */
    @Column(name = "use_title", nullable = false)
    private Boolean useTitle = false;

    /**
     * Whether to include the summary field in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "주요 요약" (Key Summary) - Required field
     * This field controls whether the key summary section is displayed.
     * It is a required field for the key summary section.
     */
    @Column(name = "use_summary", nullable = false)
    private Boolean useSummary = false;

    /**
     * Whether to include the decisions section in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "결정사항" (Decisions) - Required field
     * This field controls whether the decisions section is displayed.
     * It is a required field for the decisions section.
     */
    @Column(name = "use_decisions", nullable = false)
    private Boolean useDecisions = false;

    /**
     * Whether to include the future schedule section in the meeting minutes.
     * 
     * <p>
     * UI Section Mapping: "향후 일정" (Future Schedule) - Required field
     * This field controls whether the future schedule section is displayed.
     * It is a required field for the future schedule section.
     */
    @Column(name = "use_future_schedule", nullable = false)
    private Boolean useFutureSchedule = false;

    @Column(name = "use_remarks", nullable = false)
    private Boolean useRemarks = false;

    /**
     * Whether to include the meeting date field in the meeting minutes.
     * 
     * <p>
     * This field can be used as an individual field or as a detail field
     * within the meeting overview section.
     */
    @Column(name = "use_meeting_date", nullable = false)
    private Boolean useMeetingDate = false;

    /**
     * JSON schema defining dynamic custom fields.
     * 
     * <p>
     * This field stores a JSON object that defines additional custom fields
     * that can be added to the meeting minutes beyond the standard fields.
     * The schema structure is flexible and can be defined per template.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "fields_schema_json", nullable = true, columnDefinition = "JSON")
    private JsonNode fieldsSchemaJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "field_instructions_json", nullable = true, columnDefinition = "JSON")
    private JsonNode fieldInstructionsJson;

    /**
     * Time when the template was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the template was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public MinutesTemplate(Company company, Department department,
            TemplateCategory category, String name, String description, String prompt,
            LogoPosition logPosition, List<String> emailRecipients, List<String> orders, File logoFile, Boolean useMeetingOverview,
            String companyHeaderCenterText, DocumentSeparatorStyle documentSeparatorStyle,
            Boolean useMeetingContent,
            Boolean useAuthor, Boolean useParticipants, Boolean useTitle, Boolean useSummary, Boolean useDecisions,
            Boolean useFutureSchedule, Boolean useRemarks, Boolean useMeetingDate, JsonNode fieldsSchemaJson,
            JsonNode fieldInstructionsJson) {
        this.company = company;
        this.department = department;
        this.category = category;
        this.name = name;
        this.description = description;
        this.prompt = normalizePrompt(prompt);
        this.logPosition = logPosition;
        this.companyHeaderCenterText = normalizeHeaderText(companyHeaderCenterText);
        this.documentSeparatorStyle = documentSeparatorStyle != null ? documentSeparatorStyle : DocumentSeparatorStyle.SOLID;
        this.emailRecipients = emailRecipients != null ? emailRecipients : new ArrayList<>();
        this.orders = orders != null ? orders : new ArrayList<>();
        this.logoFile = logoFile;
        this.useMeetingOverview = useMeetingOverview != null ? useMeetingOverview : false;
        this.useMeetingContent = useMeetingContent != null ? useMeetingContent : false;
        this.useAuthor = useAuthor != null ? useAuthor : false;
        this.useParticipants = useParticipants != null ? useParticipants : false;
        this.useTitle = useTitle != null ? useTitle : false;
        this.useSummary = useSummary != null ? useSummary : false;
        this.useDecisions = useDecisions != null ? useDecisions : false;
        this.useFutureSchedule = useFutureSchedule != null ? useFutureSchedule : false;
        this.useRemarks = useRemarks != null ? useRemarks : false;
        this.useMeetingDate = useMeetingDate != null ? useMeetingDate : false;
        this.fieldsSchemaJson = fieldsSchemaJson;
        this.fieldInstructionsJson = fieldInstructionsJson;
    }

    public static String defaultPrompt() {
        return DEFAULT_PROMPT;
    }

    public String getPrompt() {
        return normalizePrompt(prompt);
    }

    private static String normalizePrompt(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return DEFAULT_PROMPT;
        }
        return prompt.trim();
    }

    private static String normalizeHeaderText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /**
     * Sets the ID of the template.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the template ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Template ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the company that owns this template.
     * 
     * @param company Company to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the department this template belongs to.
     * 
     * @param department Department to set (may be null for company-wide templates)
     */
    public void setDepartment(Department department) {
        this.department = department;
    }

    public void setCategory(TemplateCategory category) {
        this.category = category;
    }

    /**
     * Sets the name of the template.
     * 
     * @param name Template name to set (must not be null)
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets the description of the template.
     * 
     * @param description Template description to set (may be null)
     */
    public void setDescription(String description) {
        this.description = description;
    }

    public void setPrompt(String prompt) {
        this.prompt = normalizePrompt(prompt);
    }

    /**
     * Sets the logo position.
     * 
     * @param logPosition Logo position to set (must not be null)
     */
    public void setLogPosition(LogoPosition logPosition) {
        this.logPosition = logPosition;
    }

    public void setCompanyHeaderCenterText(String companyHeaderCenterText) {
        this.companyHeaderCenterText = normalizeHeaderText(companyHeaderCenterText);
    }

    public void setDocumentSeparatorStyle(DocumentSeparatorStyle documentSeparatorStyle) {
        this.documentSeparatorStyle = documentSeparatorStyle != null ? documentSeparatorStyle : DocumentSeparatorStyle.SOLID;
    }

    /**
     * Sets the list of email recipients.
     * 
     * @param emailRecipients List of email addresses (may be null, will be
     *                        converted to empty list)
     */
    public void setEmailRecipients(List<String> emailRecipients) {
        this.emailRecipients = emailRecipients != null ? emailRecipients : new ArrayList<>();
    }

    /**
     * 템플릿 의제/순서 목록을 설정한다.
     *
     * <p>
     * 호출자/맥락: 템플릿 생성/수정 서비스에서 검증을 마친 orders를 엔티티에 반영할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: 서비스 계층 List<String> -> null 안전 처리 -> 엔티티 orders 필드 저장.
     *
     * <p>
     * 부작용: 엔티티 내부 상태가 변경된다.
     *
     * <p>
     * 반환값: 반환값 없음.
     *
     * <p>
     * 아주 친절한 설명: DB에는 null 대신 빈 목록을 유지하는 편이 후속 렌더링과 비교 로직에서 안전하다.
     * 그래서 null 입력이 들어와도 자동으로 빈 리스트로 바꿔 저장한다. 이 동작은 PATCH 병합 규칙과 함께 사용될 때
     * 엔티티 상태를 일관되게 유지해 준다.
     *
     * @param orders 저장할 의제/순서 목록 (null 가능)
     */
    public void setOrders(List<String> orders) {
        this.orders = orders != null ? orders : new ArrayList<>();
    }

    /**
     * Sets the logo file.
     * 
     * @param logoFile Logo file to set (may be null)
     */
    public void setLogoFile(File logoFile) {
        this.logoFile = logoFile;
    }

    /**
     * Sets whether to include the meeting overview section.
     * 
     * @param useMeetingOverview Whether to include meeting overview section (must
     *                           not be null)
     */
    public void setUseMeetingOverview(Boolean useMeetingOverview) {
        this.useMeetingOverview = useMeetingOverview;
    }

    public void setUseMeetingContent(Boolean useMeetingContent) {
        this.useMeetingContent = useMeetingContent;
    }

    /**
     * Sets whether to include the author field.
     * 
     * @param useAuthor Whether to include author field (must not be null)
     */
    public void setUseAuthor(Boolean useAuthor) {
        this.useAuthor = useAuthor;
    }

    /**
     * Sets whether to include the participants field.
     * 
     * @param useParticipants Whether to include participants field (must not be
     *                        null)
     */
    public void setUseParticipants(Boolean useParticipants) {
        this.useParticipants = useParticipants;
    }

    /**
     * Sets whether to include the title field.
     * 
     * @param useTitle Whether to include title field (must not be null)
     */
    public void setUseTitle(Boolean useTitle) {
        this.useTitle = useTitle;
    }

    /**
     * Sets whether to include the summary field.
     * 
     * @param useSummary Whether to include summary field (must not be null)
     */
    public void setUseSummary(Boolean useSummary) {
        this.useSummary = useSummary;
    }

    /**
     * Sets whether to include the decisions section.
     * 
     * @param useDecisions Whether to include decisions section (must not be null)
     */
    public void setUseDecisions(Boolean useDecisions) {
        this.useDecisions = useDecisions;
    }

    /**
     * Sets whether to include the future schedule section.
     * 
     * @param useFutureSchedule Whether to include future schedule section (must not
     *                          be null)
     */
    public void setUseFutureSchedule(Boolean useFutureSchedule) {
        this.useFutureSchedule = useFutureSchedule;
    }

    public void setUseRemarks(Boolean useRemarks) {
        this.useRemarks = useRemarks;
    }

    /**
     * Sets whether to include the meeting date field.
     * 
     * @param useMeetingDate Whether to include meeting date field (must not be
     *                       null)
     */
    public void setUseMeetingDate(Boolean useMeetingDate) {
        this.useMeetingDate = useMeetingDate;
    }

    /**
     * Sets the JSON schema for dynamic fields.
     * 
     * @param fieldsSchemaJson JSON schema to set (may be null)
     */
    public void setFieldsSchemaJson(JsonNode fieldsSchemaJson) {
        this.fieldsSchemaJson = fieldsSchemaJson;
    }

    public void setFieldInstructionsJson(JsonNode fieldInstructionsJson) {
        this.fieldInstructionsJson = fieldInstructionsJson;
    }

    /**
     * Sets the creation timestamp of the template.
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
     * Sets the last update timestamp of the template.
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
}
