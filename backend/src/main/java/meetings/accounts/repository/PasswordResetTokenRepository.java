package meetings.accounts.repository;

import meetings.accounts.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository interface for password reset token data access.
 * 
 * <p>
 * This interface defines database operations for the PasswordResetToken entity.
 * Spring Data JPA automatically generates the implementation.
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    
    /**
     * Finds a valid password reset token by token string.
     * 
     * <p>
     * This method finds a token that:
     * <ul>
     * <li>Matches the given token string</li>
     * <li>Has not been used (isUsed = false)</li>
     * <li>Has not expired (expiresAt >= now)</li>
     * </ul>
     * 
     * @param token Token string to search for (must not be null)
     * @param now Current time for expiration comparison (must not be null)
     * @return Optional containing PasswordResetToken if found, empty Optional otherwise
     */
    Optional<PasswordResetToken> findByTokenAndIsUsedFalseAndExpiresAtAfter(String token, LocalDateTime now);
}
