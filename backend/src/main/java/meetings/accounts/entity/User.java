package meetings.accounts.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.utils.UserAuthorityUtils;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.security.core.GrantedAuthority;
import jakarta.persistence.EntityListeners;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * User entity representing system user information.
 * 
 * <p>
 * This entity represents user information in the system.
 * Implements Spring Security's UserDetails interface for authentication and
 * authorization.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>email: User email (unique, used as login ID)</li>
 * <li>username: User name</li>
 * <li>password: Encrypted password (BCrypt)</li>
 * <li>type: User type (determines permissions)</li>
 * <li>isActive: Account activation status</li>
 * </ul>
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, length = 150)
    private String username;

    @Column(length = 20)
    private String phoneNumber;

    /**
     * Gets the user's display name.
     * 
     * <p>
     * This method returns the actual username field value, which is different
     * from {@link #getUsername()} that returns the email for UserDetails interface.
     * 
     * @return User's display name
     */
    public String getName() {
        return username;
    }

    @Column(nullable = false, length = 128)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserType type = UserType.USER;

    @Column(nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "user")
    private UserAgreement agreement;

    /**
     * Memberships of this user.
     * 
     * <p>
     * This field represents all company memberships for this user.
     * When a user is deleted, all associated memberships are automatically deleted (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Membership> memberships = new ArrayList<>();

    @Builder
    public User(String email, String username, String password, UserType type, Boolean isActive, String phoneNumber) {
        this.email = email;
        this.username = username;
        this.password = password;
        this.type = type != null ? type : UserType.USER;
        this.isActive = isActive != null ? isActive : true;
        this.phoneNumber = phoneNumber;
    }

    // UserDetails implementation

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return UserAuthorityUtils.authoritiesFor(type);
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return isActive;
    }

    /**
     * Checks whether this account has system administrator privileges.
     *
     * @return true when this user's type is ADMIN
     */
    public boolean isAdmin() {
        return UserType.ADMIN == type;
    }

    /**
     * Grants system administrator privileges to this account.
     */
    public void grantAdminRole() {
        this.type = UserType.ADMIN;
    }

    /**
     * Revokes system administrator privileges from this account.
     */
    public void revokeAdminRole() {
        this.type = UserType.USER;
    }

    /**
     * Sets the ID of the user account.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the user ID
     * when creating test data. In production, the ID is automatically generated
     * by the database.
     * 
     * @param id User ID to set (must not be null)
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Sets the active status of the user account.
     * 
     * @param isActive Active status to set (must not be null)
     */
    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    /**
     * Sets the password of the user account.
     * 
     * @param password Encrypted password to set (must not be null)
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Sets the creation timestamp of the user account.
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
     * Sets the last update timestamp of the user account.
     * 
     * <p>
     * This method is primarily used for testing purposes to set the update time
     * when creating test data. In production, the timestamp is automatically
     * updated
     * by JPA Auditing when the entity is modified.
     * 
     * @param updatedAt Last update timestamp to set (may be null)
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Sets the user agreement relationship.
     * 
     * <p>
     * 사용자 약관 동의 관계를 설정합니다.
     * 
     * <p>
     * This method is used to set or clear the relationship with UserAgreement.
     * When deleting a UserAgreement, this method should be called with null to
     * release the relationship before deletion to prevent Hibernate
     * TransientObjectException.
     * 
     * @param agreement UserAgreement to associate with this user (may be null to
     *                  clear the relationship)
     */
    public void setAgreement(UserAgreement agreement) {
        this.agreement = agreement;
    }
}
