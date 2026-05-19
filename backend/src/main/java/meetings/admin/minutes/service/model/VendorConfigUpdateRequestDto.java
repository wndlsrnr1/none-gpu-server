package meetings.admin.minutes.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관리자용 벤더 설정 수정 요청 DTO
 *
 * <p>
 * 맥락: 서비스 계층에서 기존 벤더 설정을 수정하기 위해 사용되는 데이터 전달 객체입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>수정할 벤더 접속 정보, 인증 키, 모델 설정 및 활성 여부 데이터 보유</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: VendorConfigUpdateRequest -> toDto() -> VendorConfigUpdateRequestDto -> Service -> Entity 반영
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigUpdateRequestDto {
    private String vendorName;
    private String baseUrl;
    private String apiKey;
    private String adminKey;
    private String projectId;
    private String organizationId;
    private String modelName;
    private JsonNode config;
    private boolean isActive;
}
