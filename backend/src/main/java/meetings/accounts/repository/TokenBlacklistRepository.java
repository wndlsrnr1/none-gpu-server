package meetings.accounts.repository;

import java.time.Duration;

/**
 * Repository interface for managing JWT token blacklist.
 * 
 * <p>
 * This interface defines the contract for token blacklist operations.
 * Implementations can use either database or Redis storage.
 * 
 * <p>
 * Redis 전환 가능: {@code jwt.blacklist.storage=redis} 설정 시 Redis 구현체 사용
 * 
 * <p>
 * Operations:
 * <ul>
 * <li>Add token to blacklist with TTL</li>
 * <li>Check if token is blacklisted</li>
 * </ul>
 */
public interface TokenBlacklistRepository {

    /**
     * Adds a token to the blacklist with the specified TTL.
     * 
     * @param token Token to blacklist (must not be null)
     * @param ttl   Time to live for the blacklist entry (must not be null)
     */
    void addToBlacklist(String token, Duration ttl);

    /**
     * Checks if a token is blacklisted.
     * 
     * @param token Token to check (must not be null)
     * @return true if the token is blacklisted, false otherwise
     */
    boolean isBlacklisted(String token);
}

