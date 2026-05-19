package meetings.admin.minutes.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.entity.VendorConfig;

import java.time.LocalDateTime;

/**
 * 관리자용 벤더 설정 정보 DTO
 *
 * <p>
 * 맥락: 서비스 계층 내에서 벤더 설정 데이터를 전달하거나 컨트롤러로 반환할 때 사용되는 공통 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 설정의 모든 필드 정보(ID, 접속 정보, API Key 등)를 보유</li>
 *   <li>엔티티 객체를 DTO 객체로 변환하는 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: VendorConfig Entity -> of() -> VendorConfigDto -> Controller (VendorConfigResponse로 변환됨)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigDto {
    private Long id;
    private String vendorName;
    private String configAlias;
    private String baseUrl;
    private String apiKey;
    private String adminKey;
    private String projectId;
    private String organizationId;
    private String modelName;
    private JsonNode config;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VendorConfigDto of(VendorConfig entity) {
        return VendorConfigDto.builder()
                .id(entity.getId())
                .vendorName(entity.getVendorName())
                .configAlias(entity.getConfigAlias())
                .baseUrl(entity.getBaseUrl())
                .apiKey(entity.getApiKey())
                .adminKey(entity.getAdminKey())
                .projectId(entity.getProjectId())
                .organizationId(entity.getOrganizationId())
                .modelName(entity.getModelName())
                .config(entity.getConfig())
                .isActive(entity.isActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
