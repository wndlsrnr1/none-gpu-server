package meetings.config;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * QueryDSL 설정 클래스 / QueryDSL configuration class.
 *
 * <p>
 * 맥락: JPA와 QueryDSL의 통합을 설정하여 타입 안전한 동적 쿼리 생성을 지원합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>{@link JPAQueryFactory}를 Bean으로 등록</li>
 *   <li>리포지토리 계층에서 QueryDSL을 사용할 수 있는 환경 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: EntityManager -> JPAQueryFactory -> Custom Repository
 *
 * <p>
 * 부작용: 리포지토리에서 복잡한 동적 쿼리 작성이 가능해짐
 *
 * <p>
 * This class configures QueryDSL integration with JPA.
 * It registers a {@link JPAQueryFactory} bean which is required for
 * creating type-safe dynamic queries using QueryDSL in repositories.
 */
@Configuration
public class QueryDslConfig {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Creates a JPAQueryFactory bean.
     *
     * <p>
     * The JPAQueryFactory is the main entry point for QueryDSL JPA support.
     * It allows creating queries based on the JPA EntityManager.
     *
     * @return A new JPAQueryFactory instance
     */
    @Bean
    public JPAQueryFactory jpaQueryFactory() {
        return new JPAQueryFactory(entityManager);
    }
}
