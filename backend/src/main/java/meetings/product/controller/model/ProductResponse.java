package meetings.product.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 상품 응답 정보를 담는 컨트롤러 DTO / Controller DTO for Product response.
 *
 * <p>
 * 맥락: 상품의 상세 정보를 클라이언트에게 반환할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 상세 정보(ID, 이름, 양, 가격, 리소스 타입 등) 유지</li>
 *   <li>서비스 DTO로부터 응답 DTO 생성을 위한 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: ProductDto -> ProductResponse -> Client (JSON)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "상품 응답 / Product Response")
public class ProductResponse {

    @Schema(description = "상품 ID / Product ID", example = "1")
    private Long id;

    @Schema(description = "상품명 / Product Name", example = "Basic Credit Pack")
    private String name;

    @Schema(description = "리소스 양 / Resource Amount", example = "100")
    private BigDecimal amount;

    @Schema(description = "가격 / Price", example = "10000")
    private BigDecimal price;

    @Schema(description = "리소스 타입 / Resource Type", example = "CREDIT")
    private ResourceType resourceType;

    @Schema(description = "생성 일시 / Created At")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시 / Updated At")
    private LocalDateTime updatedAt;

    public static ProductResponse of(ProductDto dto) {
        return ProductResponse.builder()
                .id(dto.getId())
                .name(dto.getName())
                .amount(dto.getAmount())
                .price(dto.getPrice())
                .resourceType(dto.getResourceType())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
