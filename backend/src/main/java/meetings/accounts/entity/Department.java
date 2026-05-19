package meetings.accounts.entity;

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
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Department entity representing department information within a company.
 * 
 * <p>
 * This entity represents a department within a company. A department belongs to
 * a single company and can have multiple memberships.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>company: The company this department belongs to</li>
 * <li>name: Department name</li>
 * <li>isActive: Whether the department is currently active</li>
 * <li>createdAt: Department creation timestamp</li>
 * <li>updatedAt: Last update timestamp</li>
 * </ul>
 */
@Entity
@Table(name = "departments", indexes = {
        @Index(name = "idx_department_company", columnList = "company_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Department(Company company, String name, Boolean isActive) {
        this.company = company;
        this.name = name;
        this.isActive = isActive != null ? isActive : true;
    }

    /**
     * Sets the ID of the department.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the department ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Department ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the company this department belongs to.
     * 
     * @param company Company to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the name of the department.
     * 
     * @param name Department name to set (must not be null)
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets the active status of the department.
     * 
     * @param isActive Active status to set (must not be null)
     */
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    /**
     * Sets the creation timestamp of the department.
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
     * Sets the last update timestamp of the department.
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
