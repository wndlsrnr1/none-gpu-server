package meetings.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 설정 클래스 / Configuration class for Redis.
 * 
 * <p>
 * 맥락: Redis 연동을 위한 {@link RedisTemplate}을 설정하여 캐싱이나 토큰 관리 등에 활용합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>문자열 기반의 RedisTemplate Bean 생성</li>
 *   <li>직렬화 방식(Serializer) 설정</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Application -> RedisTemplate -> Redis Server
 *
 * <p>
 * 부작용: Redis 서버와의 데이터 송수신 가능 상태가 됨
 * 
 * <p>
 * This class configures RedisTemplate beans for Redis operations.
 * It provides a String-based RedisTemplate for token blacklist management.
 */
@Configuration
public class RedisConfig {

    /**
     * Creates a RedisTemplate bean for String key-value operations.
     * 
     * <p>
     * This template is used for token blacklist management where
     * both keys and values are strings.
     * 
     * @param connectionFactory Redis connection factory
     * @return RedisTemplate configured for String operations
     */
    @Bean
    public RedisTemplate<String, String> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());
        return template;
    }
}

