package meetings.template.entity;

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
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * DefaultTemplate entity representing the default template for a company or
 * department.
 * 
 * <p>
 * This entity stores which template is set as the default template for a
 * company
 * or department. Only one default template can exist per company (when
 * department is null)
 * or per department (when department is not null).
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>Company-level default: When department is null, this represents the
 * company-wide
 * default template</li>
 * <li>Department-level default: When department is not null, this represents
 * the
 * department-specific default template</li>
 * <li>One default per scope: Only one default template can exist per company or
 * department</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>company: Company that owns this default template (required)</li>
 * <li>department: Department this default template belongs to (nullable, null
 * means
 * company-wide default template)</li>
 * <li>template: The template that is set as default (required)</li>
 * </ul>
 * 
 * <p>
 * Relationships:
 * <ul>
 * <li>Many-to-one with Company (required, owner of the default template)</li>
 * <li>Many-to-one with Department (optional, null for company-wide default
 * templates)</li>
 * <li>Many-to-one with MinutesTemplate (required, the default template)</li>
 * </ul>
 */
@Entity
@Table(name = "default_templates", indexes = {
        @Index(name = "idx_default_template_company", columnList = "company_id"),
        @Index(name = "idx_default_template_department", columnList = "department_id"),
        @Index(name = "idx_default_template_template", columnList = "template_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_default_template_company", columnNames = { "company_id" })
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DefaultTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Company that owns this default template.
     * 
     * <p>
     * This field is required and cannot be null.
     * All default templates must be associated with a company as the owner.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    /**
     * Department this default template belongs to.
     * 
     * <p>
     * This field is optional and may be null.
     * When null, the default template is a company-wide default template.
     * When set, the default template is specific to that department.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = true)
    private Department department;

    /**
     * The template that is set as default.
     * 
     * <p>
     * This field is required and cannot be null.
     * This is the template that will be used as the default for the company or
     * department.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private MinutesTemplate template;

    /**
     * Time when the default template was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the default template was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public DefaultTemplate(Company company, Department department, MinutesTemplate template) {
        this.company = company;
        this.department = department;
        this.template = template;
    }

    /**
     * Sets the ID of the default template.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the default
     * template ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Default template ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the company that owns this default template.
     * 
     * @param company Company to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the department this default template belongs to.
     * 
     * @param department Department to set (may be null for company-wide default
     *                   templates)
     */
    public void setDepartment(Department department) {
        this.department = department;
    }

    /**
     * Sets the template that is set as default.
     * 
     * @param template Template to set as default (must not be null)
     */
    public void setTemplate(MinutesTemplate template) {
        this.template = template;
    }

    /**
     * Sets the creation timestamp of the default template.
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
     * Sets the last update timestamp of the default template.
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
