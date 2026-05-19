package meetings.admin.product.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;

import java.math.BigDecimal;

/**
 * 관리자용 상품 수정 요청 모델
 *
 * <p>
 * 맥락: 관리자가 기존 상품 정보를 수정할 때 클라이언트로부터 전달받는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>수정할 상품명, 가격, 리소스 양 등에 대한 유효성 검증 및 데이터 바인딩</li>
 *   <li>컨트롤러 계층의 요청 데이터를 서비스 계층의 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request Body -> AdminProductUpdateRequest -> toDto() -> ProductDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "상품 수정 요청 (관리자) / Product Update Request (Admin)")
public class AdminProductUpdateRequest {

    @NotBlank(message = "Product name is required")
    @Schema(description = "상품명 / Product Name", example = "Basic Credit Pack")
    private String name;

    @NotNull(message = "Resource amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be greater than 0")
    @Schema(description = "리소스 양 / Resource Amount", example = "100")
    private BigDecimal amount;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", message = "Price must be greater than or equal to 0")
    @Schema(description = "가격 / Price", example = "10000")
    private BigDecimal price;

    @NotNull(message = "Resource type is required")
    @Schema(description = "리소스 타입 (CREDIT: AI 크레딧, STORAGE_BYTE: 저장 용량) / Resource Type (CREDIT: AI Credits, STORAGE_BYTE: Storage Capacity)", example = "CREDIT")
    private ResourceType resourceType;

    public ProductDto toDto() {
        return ProductDto.builder()
                .name(name)
                .amount(amount)
                .price(price)
                .resourceType(resourceType)
                .build();
    }
}
