package meetings.admin.minutes.controller.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.minutes.service.model.VendorConfigUpdateRequestDto;

/**
 * 관리자용 벤더 설정 수정 요청 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 기존 벤더 설정을 수정할 때 클라이언트로부터 전달받는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>수정할 벤더 명, API Key, 모델 정보 등 입력 데이터 바인딩</li>
 *   <li>컨트롤러 계층의 요청 데이터를 서비스 계층의 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request Body -> VendorConfigUpdateRequest -> toDto() -> VendorConfigUpdateRequestDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigUpdateRequest {

    private String vendorName;
    private String baseUrl;
    private String apiKey;
    private String adminKey;
    private String projectId;
    private String organizationId;
    private String modelName;
    private JsonNode config;
    @JsonProperty("isActive")
    private boolean isActive;

    public VendorConfigUpdateRequestDto toDto() {
        return VendorConfigUpdateRequestDto.builder()
                .vendorName(vendorName)
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .adminKey(adminKey)
                .projectId(projectId)
                .organizationId(organizationId)
                .modelName(modelName)
                .config(config)
                .isActive(isActive)
                .build();
    }
}
