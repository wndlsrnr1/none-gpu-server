package meetings.admin.minutes.controller.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.minutes.service.model.VendorConfigCreateRequestDto;

/**
 * 관리자용 벤더 설정 생성 요청 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 새로운 STT/AI 벤더 설정을 등록할 때 클라이언트로부터 전달받는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벤더 명, 별칭, 접속 URL, API Key 등 필수 설정값의 제약 조건 검증 및 바인딩</li>
 *   <li>컨트롤러 계층의 요청 데이터를 서비스 계층의 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request Body -> VendorConfigCreateRequest -> toDto() -> VendorConfigCreateRequestDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigCreateRequest {

    @NotBlank
    private String vendorName;

    @NotBlank
    private String configAlias;

    @NotBlank
    private String baseUrl;

    @NotBlank
    private String apiKey;

    private String adminKey;
    private String projectId;
    private String organizationId;
    private String modelName;
    private JsonNode config;
    @JsonProperty("isActive")
    private boolean isActive;

    public VendorConfigCreateRequestDto toDto() {
        return VendorConfigCreateRequestDto.builder()
                .vendorName(vendorName)
                .configAlias(configAlias)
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
