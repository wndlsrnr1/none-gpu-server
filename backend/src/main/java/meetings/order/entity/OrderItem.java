package meetings.order.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.product.entity.Product;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 주문에 포함된 상품 항목을 나타내는 엔티티입니다.
 * OrderItem entity representing a product item in an order.
 *
 * <p>
 * 맥락: 주문(Order)과 상품(Product) 간의 연관 관계를 나타내며, 주문 시점의 상품 가격과 수량을 보관합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>특정 주문에 속한 개별 상품 정보 관리</li>
 *   <li>주문 시점의 스냅샷 가격(price) 및 구매 수량 저장</li>
 *   <li>Order 엔티티와의 다대일(N:1) 관계 유지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Product -> OrderItem (Creation) -> Order (Aggregation)
 *
 * <p>
 * 부작용: 데이터베이스 order_items 테이블에 레코드 저장
 */
@Entity
@Table(name = "order_items", indexes = {
        @Index(name = "idx_order_item_order", columnList = "order_id"),
        @Index(name = "idx_order_item_product", columnList = "product_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Getter
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Order that contains this item.
     * 
     * <p>
     * This field is required and cannot be null.
     * All order items must be associated with an order.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /**
     * Product being ordered.
     * 
     * <p>
     * This field is required and cannot be null.
     * All order items must be associated with a product.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /**
     * Quantity of the product ordered.
     * 
     * <p>
     * This represents the number of units of this product in the order.
     * Must be greater than zero.
     */
    @Column(nullable = false)
    private Integer quantity;

    /**
     * Price per unit at the time of order creation.
     * 
     * <p>
     * This represents the price of the product at the time the order was created.
     * This price is stored to maintain historical accuracy even if the product
     * price changes later.
     * It should match the product price at the time of order creation.
     */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    /**
     * Time when the order item was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the order item was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Sets the order that contains this item.
     * 
     * <p>
     * This method manages the bidirectional relationship between Order and
     * OrderItem.
     * It should be called when adding an OrderItem to an Order.
     * 
     * @param order Order entity to associate with this item (must not be null)
     */
    public void setOrder(Order order) {
        this.order = order;
    }
}