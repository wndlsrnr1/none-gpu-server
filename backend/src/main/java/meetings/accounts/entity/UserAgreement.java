package meetings.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.EntityListeners;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * User agreement entity.
 * 
 * <p>
 * This entity stores the terms and conditions that the user agreed to during
 * registration.
 * Has a OneToOne relationship with User.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>user: User who agreed to the terms</li>
 * <li>termsOfService: Terms of service agreement status</li>
 * <li>privacyPolicy: Privacy policy agreement status</li>
 * <li>over14: Age 14 or older agreement status</li>
 * <li>marketingOptIn: Marketing consent status (optional)</li>
 * </ul>
 */
@Entity
@Table(name = "user_agreements")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class UserAgreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "terms_of_service", nullable = false)
    private Boolean termsOfService;

    @Column(name = "privacy_policy", nullable = false)
    private Boolean privacyPolicy;

    @Column(name = "over_14", nullable = false)
    private Boolean over14;

    @Column(name = "marketing_opt_in", nullable = false)
    private Boolean marketingOptIn = false;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public UserAgreement(User user, Boolean termsOfService, Boolean privacyPolicy,
            Boolean over14, Boolean marketingOptIn) {
        this.user = user;
        this.termsOfService = termsOfService;
        this.privacyPolicy = privacyPolicy;
        this.over14 = over14;
        this.marketingOptIn = marketingOptIn != null ? marketingOptIn : false;
    }
}
