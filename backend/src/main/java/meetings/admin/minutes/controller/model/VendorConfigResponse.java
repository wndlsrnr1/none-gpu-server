package meetings.admin.minutes.controller.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.minutes.service.model.VendorConfigDto;

import java.time.LocalDateTime;

/**
 * 관리자용 벤더 설정 응답 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 벤더 설정 목록이나 상세 정보를 조회할 때 클라이언트에게 반환되는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 설정의 식별자, 이름, 접속 정보, 활성 여부 등을 포함</li>
 *   <li>서비스 계층의 DTO를 컨트롤러 계층의 응답 모델로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: VendorConfigDto -> of() -> VendorConfigResponse -> HTTP Response Body
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigResponse {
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
    @JsonProperty("isActive")
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VendorConfigResponse of(VendorConfigDto dto) {
        return VendorConfigResponse.builder()
                .id(dto.getId())
                .vendorName(dto.getVendorName())
                .configAlias(dto.getConfigAlias())
                .baseUrl(dto.getBaseUrl())
                .apiKey(dto.getApiKey())
                .adminKey(dto.getAdminKey())
                .projectId(dto.getProjectId())
                .organizationId(dto.getOrganizationId())
                .modelName(dto.getModelName())
                .config(dto.getConfig())
                .isActive(dto.isActive())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
