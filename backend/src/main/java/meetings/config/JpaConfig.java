package meetings.config;

import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.boot.model.naming.PhysicalNamingStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA (Java Persistence API) 설정 클래스 / JPA (Java Persistence API) configuration class.
 * 
 * <p>
 * 맥락: JPA Auditing 기능을 활성화하여 엔티티의 생성/수정 시각을 자동으로 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>JPA Auditing 활성화 ({@code @CreatedDate}, {@code @LastModifiedDate} 등 지원)</li>
 *   <li>데이터베이스 물리 명명 전략(Naming Strategy) 설정 (camelCase -> snake_case)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Entity Save/Update -> JpaAuditing -> Database
 *
 * <p>
 * 부작용: 엔티티 저장 시 생성/수정 시각 필드가 자동으로 채워짐
 * 
 * <p>
 * This class enables JPA Auditing functionality.
 * JPA Auditing automatically manages entity creation time, modification time,
 * etc.
 * 
 * <p>
 * The {@code @EnableJpaAuditing} annotation enables the following features:
 * <ul>
 * <li>{@code @CreatedDate}: Automatically stores current time when entity is
 * created</li>
 * <li>{@code @LastModifiedDate}: Automatically updates current time when entity
 * is modified</li>
 * <li>{@code @CreatedBy}: Stores entity creator information (optional)</li>
 * <li>{@code @LastModifiedBy}: Stores entity modifier information
 * (optional)</li>
 * </ul>
 * 
 * <p>
 * Using this feature eliminates the need for developers to manually set
 * creation/modification times each time.
 * 
 * <p>
 * This class also configures Hibernate's physical naming strategy to
 * automatically convert
 * camelCase field names to snake_case column names in the database.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {

    /**
     * Configures Hibernate's physical naming strategy.
     * 
     * <p>
     * This bean automatically converts camelCase Java field names to snake_case
     * database column names.
     * For example, {@code isActive} becomes {@code is_active}, {@code userId}
     * becomes {@code user_id}.
     * 
     * <p>
     * This eliminates the need to explicitly specify {@code @Column(name = "...")}
     * annotations
     * for most fields, making entity code cleaner and more maintainable.
     * 
     * <p>
     * Note: If a field already has an explicit {@code @Column(name = "...")}
     * annotation,
     * that annotation takes precedence over this naming strategy.
     * 
     * @return PhysicalNamingStrategy instance that converts camelCase to snake_case
     */
    @Bean
    public PhysicalNamingStrategy physicalNamingStrategy() {
        return new CamelCaseToUnderscoresNamingStrategy();
    }
}
