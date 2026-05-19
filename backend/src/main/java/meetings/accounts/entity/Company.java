package meetings.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.EntityListeners;
import java.time.LocalDateTime;

/**
 * Company entity representing company information.
 * 
 * <p>
 * This entity represents a company in the system. A company is the primary
 * billing entity and can have multiple departments and memberships.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>name: Company name (initially set as UUID, can be updated later)</li>
 * <li>createdAt: Company creation timestamp</li>
 * <li>updatedAt: Last update timestamp</li>
 * </ul>
 * 
 * <p>
 * Future extensibility:
 * <ul>
 * <li>Payment-related fields can be added (e.g., subscriptionStatus,
 * planType)</li>
 * </ul>
 */
@Entity
@Table(name = "companies")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Company(String name) {
        this.name = name;
    }

    /**
     * Sets the ID of the company.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the company ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Company ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the name of the company.
     * 
     * @param name Company name to set (must not be null)
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets the creation timestamp of the company.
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
     * Sets the last update timestamp of the company.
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
