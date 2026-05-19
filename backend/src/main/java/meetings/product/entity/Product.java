package meetings.product.entity;

import jakarta.persistence.*;
import lombok.*;
import meetings.global.enums.ResourceType;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 구매 가능한 상품 정보를 나타내는 엔티티 클래스 / Product entity representing a purchasable item.
 * 
 * <p>
 * 맥락: 사용자가 구매하여 크레딧이나 저장공간을 확보할 수 있는 상품의 정보를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품명, 지급 리소스 양, 가격, 리소스 타입 등 핵심 정보 유지</li>
 *   <li>상품 정보 수정 로직 제공</li>
 *   <li>JPA Auditing을 통한 생성/수정 시각 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Admin -> Product Entity -> Database -> User Service
 *
 * <p>
 * 부작용: 데이터베이스 products 테이블과 동기화
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_product_resource_type", columnList = "resource_type"),
    @Index(name = "idx_product_name", columnList = "name")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount; // Resource amount (e.g., credit count or bytes)

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false)
    private ResourceType resourceType;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Updates the product information.
     */
    public void update(String name, BigDecimal amount, BigDecimal price, ResourceType resourceType) {
        this.name = name;
        this.amount = amount;
        this.price = price;
        this.resourceType = resourceType;
    }
}
