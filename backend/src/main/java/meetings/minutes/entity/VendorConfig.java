package meetings.minutes.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * AI 서비스 벤더 설정을 나타내는 엔티티.
 *
 * <p>
 * 맥락: Google Vertex AI, OpenAI 등 외부 AI 모델과의 연동을 위한 API 키, 엔드포인트 URL, 모델명 등을 저장한다.
 * 서비스 계층에서 AI 호출 시 이 설정을 조회하여 요청 객체를 구성한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>AI 벤더사 명칭 및 식별을 위한 별칭(configAlias) 관리</li>
 *   <li>API 접근을 위한 Base URL 및 인증 키(API Key, Admin Key) 보관</li>
 *   <li>클라우드 프로젝트 정보(Project ID, Organization ID) 및 사용할 모델명 관리</li>
 *   <li>벤더별 특화된 추가 설정 정보를 JSON 형식으로 보관</li>
 *   <li>설정의 활성화 상태 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: VendorConfigService -> VendorConfig 조회 -> AI Client (인증 및 호출)
 *
 * <p>
 * 부작용: JPA Auditing을 통한 생성/수정 시간 기록
 */
@Entity
@Table(name = "vendor_config")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class VendorConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vendor_name", nullable = false)
    private String vendorName;

    @Column(name = "config_alias", nullable = false, unique = true)
    private String configAlias;

    @Column(name = "base_url", nullable = false)
    private String baseUrl;

    @Column(name = "api_key", nullable = false)
    private String apiKey;

    @Column(name = "admin_key")
    private String adminKey;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "organization_id")
    private String organizationId;

    @Column(name = "model_name")
    private String modelName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", columnDefinition = "JSON")
    private JsonNode config;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public VendorConfig(String vendorName, String configAlias, String baseUrl, String apiKey,
            String adminKey, String projectId, String organizationId, String modelName,
            JsonNode config, boolean isActive) {
        this.vendorName = vendorName;
        this.configAlias = configAlias;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.adminKey = adminKey;
        this.projectId = projectId;
        this.organizationId = organizationId;
        this.modelName = modelName;
        this.config = config;
        this.isActive = isActive;
    }

    public void update(String vendorName, String baseUrl, String apiKey, String adminKey,
            String projectId, String organizationId, String modelName,
            JsonNode config, boolean isActive) {
        this.vendorName = vendorName;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.adminKey = adminKey;
        this.projectId = projectId;
        this.organizationId = organizationId;
        this.modelName = modelName;
        this.config = config;
        this.isActive = isActive;
    }
}
