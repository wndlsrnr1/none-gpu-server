package meetings.admin.minutes.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관리자용 벤더 설정 생성 요청 DTO
 *
 * <p>
 * 맥락: 서비스 계층에서 새로운 벤더 설정을 생성하기 위해 사용되는 데이터 전달 객체입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>생성할 벤더의 기본 정보 및 상세 설정값 데이터 보유</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: VendorConfigCreateRequest -> toDto() -> VendorConfigCreateRequestDto -> Service -> Entity 생성
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VendorConfigCreateRequestDto {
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
}
