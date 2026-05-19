package meetings.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Entity representing a blacklisted refresh token.
 * 
 * <p>
 * This entity stores refresh tokens that have been blacklisted (e.g., after
 * logout).
 * Blacklisted tokens are stored until they expire, after which they can be
 * cleaned up.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>token: Refresh token string (unique, indexed)</li>
 * <li>expiresAt: Token expiration time</li>
 * <li>createdAt: When the token was added to blacklist</li>
 * </ul>
 */
@Entity
@Table(name = "blacklisted_tokens", indexes = {
        @Index(name = "idx_blacklisted_tokens_token", columnList = "token", unique = true),
        @Index(name = "idx_blacklisted_tokens_expires_at", columnList = "expiresAt")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class BlacklistedToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 500)
    private String token;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public BlacklistedToken(String token, LocalDateTime expiresAt) {
        this.token = token;
        this.expiresAt = expiresAt;
    }
}
