package meetings.admin.product.controller.model;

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
 * 관리자용 상품 응답 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 상품 목록이나 상세 정보를 조회할 때 클라이언트에게 반환되는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 식별자, 이름, 제공 리소스 양, 가격, 리소스 타입 및 관리용 감사 필드 포함</li>
 *   <li>서비스 계층의 DTO를 컨트롤러 계층의 응답 모델로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: ProductDto -> of() -> AdminProductResponse -> HTTP Response Body
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "상품 응답 (관리자) / Product Response (Admin)")
public class AdminProductResponse {

    @Schema(description = "상품 ID / Product ID", example = "1")
    private Long id;

    @Schema(description = "상품명 / Product Name", example = "Basic Credit Pack")
    private String name;

    @Schema(description = "리소스 양 / Resource Amount", example = "100")
    private BigDecimal amount;

    @Schema(description = "가격 / Price", example = "10000")
    private BigDecimal price;

    @Schema(description = "리소스 타입 (CREDIT: AI 크레딧, STORAGE_BYTE: 저장 용량) / Resource Type (CREDIT: AI Credits, STORAGE_BYTE: Storage Capacity)", example = "CREDIT")
    private ResourceType resourceType;

    @Schema(description = "생성 일시 / Created At")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시 / Updated At")
    private LocalDateTime updatedAt;

    public static AdminProductResponse of(ProductDto dto) {
        return AdminProductResponse.builder()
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
