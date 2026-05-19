package meetings.accounts.entity;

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
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Membership entity representing a user's membership in a company.
 * 
 * <p>
 * This entity represents the relationship between a user and a company,
 * including the user's role and status within the company. A user can have
 * multiple memberships (one per company), and each membership can optionally
 * be associated with a department.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>user: The user who is a member of the company</li>
 * <li>company: The company the user belongs to</li>
 * <li>department: The department within the company (nullable, COMPANY_ADMIN
 * typically has null)</li>
 * <li>role: The user's role within the company</li>
 * <li>status: The membership status (ACTIVE, LEFT, DISABLED)</li>
 * <li>createdAt: Membership creation timestamp</li>
 * <li>updatedAt: Last update timestamp</li>
 * </ul>
 * 
 * <p>
 * Constraints:
 * <ul>
 * <li>UNIQUE(user_id, company_id): A user can have only one membership per
 * company</li>
 * <li>department_id is nullable and not part of the unique constraint</li>
 * </ul>
 */
@Entity
@Table(name = "memberships", uniqueConstraints = {
        @UniqueConstraint(name = "uk_membership_user_company", columnNames = { "user_id", "company_id" })
}, indexes = {
        @Index(name = "idx_membership_user", columnList = "user_id"),
        @Index(name = "idx_membership_company", columnList = "company_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = true)
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipStatus status = MembershipStatus.ACTIVE;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Membership(User user, Company company, Department department, MembershipRole role,
            MembershipStatus status) {
        this.user = user;
        this.company = company;
        this.department = department;
        this.role = role;
        this.status = status != null ? status : MembershipStatus.ACTIVE;
    }

    /**
     * Sets the ID of the membership.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the membership ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id Membership ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the user of this membership.
     * 
     * @param user User to set (must not be null)
     */
    public void setUser(User user) {
        this.user = user;
    }

    /**
     * Sets the company of this membership.
     * 
     * @param company Company to set (must not be null)
     */
    public void setCompany(Company company) {
        this.company = company;
    }

    /**
     * Sets the department of this membership.
     * 
     * @param department Department to set (may be null for COMPANY_ADMIN)
     */
    public void setDepartment(Department department) {
        this.department = department;
    }

    /**
     * Sets the role of this membership.
     * 
     * @param role Role to set (must not be null)
     */
    public void setRole(MembershipRole role) {
        this.role = role;
    }

    /**
     * Sets the status of this membership.
     * 
     * @param status Status to set (must not be null)
     */
    public void setStatus(MembershipStatus status) {
        this.status = status;
    }

    /**
     * Sets the creation timestamp of the membership.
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
     * Sets the last update timestamp of the membership.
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
