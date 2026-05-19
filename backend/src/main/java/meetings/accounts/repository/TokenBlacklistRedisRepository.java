package meetings.accounts.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Redis implementation of TokenBlacklistRepository.
 * 
 * <p>
 * This class implements token blacklist operations using Redis.
 * Blacklisted tokens are stored with a TTL matching the token's expiration time
 * to ensure automatic cleanup.
 * 
 * <p>
 * Redis 전환 가능: {@code jwt.blacklist.storage=redis} 설정 시 Redis 구현체 사용
 * 
 * <p>
 * This implementation is only active when {@code jwt.blacklist.storage=redis}
 * is configured in application properties.
 * 
 * <p>
 * Operations:
 * <ul>
 * <li>Add token to blacklist with TTL</li>
 * <li>Check if token is blacklisted</li>
 * </ul>
 */
@Repository
@ConditionalOnProperty(name = "jwt.blacklist.storage", havingValue = "redis")
@RequiredArgsConstructor
public class TokenBlacklistRedisRepository implements TokenBlacklistRepository {

    private static final String BLACKLIST_KEY_PREFIX = "jwt:blacklist:";

    private final RedisTemplate<String, String> redisTemplate;

    @Override
    public void addToBlacklist(String token, Duration ttl) {
        String key = BLACKLIST_KEY_PREFIX + token;
        redisTemplate.opsForValue().set(key, "blacklisted", ttl.toSeconds(), TimeUnit.SECONDS);
    }

    @Override
    public boolean isBlacklisted(String token) {
        String key = BLACKLIST_KEY_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}
