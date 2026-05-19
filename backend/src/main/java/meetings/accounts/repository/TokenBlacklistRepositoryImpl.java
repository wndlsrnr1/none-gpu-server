package meetings.accounts.repository;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.BlacklistedToken;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Database implementation of TokenBlacklistRepository.
 * 
 * <p>
 * This class implements token blacklist operations using JPA/MySQL.
 * Tokens are stored in the database until they expire.
 * 
 * <p>
 * This is the default implementation.
 * 
 * <p>
 * Redis 전환 가능: {@code jwt.blacklist.storage=redis} 설정 시 Redis 구현체 사용
 * 
 * <p>
 * Note: This class is not annotated with @Repository to prevent automatic
 * bean registration. It is registered as a bean in TokenBlacklistConfig.
 */
@RequiredArgsConstructor
public class TokenBlacklistRepositoryImpl implements TokenBlacklistRepository {

    private final TokenBlacklistJpaRepository jpaRepository;

    @Override
    public void addToBlacklist(String token, Duration ttl) {
        LocalDateTime expiresAt = LocalDateTime.now().plus(ttl);

        // Check if token already exists
        if (!jpaRepository.existsByToken(token)) {
            BlacklistedToken blacklistedToken = BlacklistedToken.builder()
                    .token(token)
                    .expiresAt(expiresAt)
                    .build();
            jpaRepository.save(blacklistedToken);
        }
    }

    @Override
    public boolean isBlacklisted(String token) {
        return jpaRepository.existsByToken(token);
    }
}
