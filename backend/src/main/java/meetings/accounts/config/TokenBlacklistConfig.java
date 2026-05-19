package meetings.accounts.config;

import meetings.accounts.repository.TokenBlacklistJpaRepository;
import meetings.accounts.repository.TokenBlacklistRepository;
import meetings.accounts.repository.TokenBlacklistRepositoryImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Configuration class for token blacklist repository implementation selection.
 * 
 * <p>
 * This class selects which implementation of TokenBlacklistRepository to use
 * based on configuration properties.
 * 
 * <p>
 * Default: Database implementation (TokenBlacklistRepositoryImpl)
 * 
 * <p>
 * Redis 전환 가능: {@code jwt.blacklist.storage=redis} 설정 시 Redis 구현체 사용
 * 
 * <p>
 * The Redis implementation uses {@code @ConditionalOnProperty} to activate only
 * when configured. The DB implementation is the default and uses
 * {@code @ConditionalOnMissingBean} to ensure it's used when Redis is not
 * configured.
 */
@Configuration
public class TokenBlacklistConfig {

    /**
     * Creates the database implementation bean.
     * 
     * <p>
     * This bean is created when no other TokenBlacklistRepository bean exists
     * (i.e., when Redis is not configured). It is marked as @Primary to ensure
     * it takes precedence when multiple implementations are available.
     * 
     * @param jpaRepository JPA repository for blacklisted tokens
     * @return TokenBlacklistRepository instance (DB implementation)
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(TokenBlacklistRepository.class)
    public TokenBlacklistRepository tokenBlacklistRepository(
            TokenBlacklistJpaRepository jpaRepository) {
        return new TokenBlacklistRepositoryImpl(jpaRepository);
    }
}
