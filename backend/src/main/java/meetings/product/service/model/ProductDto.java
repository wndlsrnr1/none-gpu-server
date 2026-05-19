package meetings.product.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service DTO for Product.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDto {
    private Long id;
    private String name;
    private BigDecimal amount;
    private BigDecimal price;
    private ResourceType resourceType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductDto of(Product product) {
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .amount(product.getAmount())
                .price(product.getPrice())
                .resourceType(product.getResourceType())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
