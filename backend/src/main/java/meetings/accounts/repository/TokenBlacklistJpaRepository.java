package meetings.accounts.repository;

import meetings.accounts.entity.BlacklistedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * JPA Repository for blacklisted token data access.
 * 
 * <p>
 * This interface defines database operations for the BlacklistedToken entity.
 * Spring Data JPA automatically generates the implementation.
 */
public interface TokenBlacklistJpaRepository extends JpaRepository<BlacklistedToken, Long> {

    /**
     * Finds a blacklisted token by token string.
     * 
     * @param token Token string to find (must not be null)
     * @return Optional containing BlacklistedToken if exists, empty Optional
     *         otherwise
     */
    Optional<BlacklistedToken> findByToken(String token);

    /**
     * Checks if a token is blacklisted.
     * 
     * @param token Token string to check (must not be null)
     * @return true if token is blacklisted, false otherwise
     */
    boolean existsByToken(String token);

    /**
     * Deletes all blacklisted tokens that have expired before the given time.
     * 
     * <p>
     * This method is used for cleaning up expired tokens from the database.
     * 
     * @param now Current time to compare against (must not be null)
     * @return Number of deleted tokens
     */
    long deleteByExpiresAtBefore(LocalDateTime now);
}
