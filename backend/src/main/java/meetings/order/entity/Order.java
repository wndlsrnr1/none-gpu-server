package meetings.order.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.User;
import meetings.global.enums.OrderStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 구매 주문 정보를 나타내는 엔티티입니다.
 * Order entity representing a purchase order.
 *
 * <p>
 * 맥락: 사용자가 상품(크레딧, 저장공간 등)을 구매하기 위해 생성한 주문의 전체 상태를 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 소유자(User) 및 포함된 항목(OrderItem) 관리</li>
 *   <li>주문의 수명주기(생성 -> 결제 -> 이행 -> 취소/실패) 상태 관리</li>
 *   <li>전체 주문 금액 계산 및 보관</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: User Input -> Order (PENDING) -> Payment -> Order (PAID/FULFILLED)
 *
 * <p>
 * 부작용: 데이터베이스 orders 테이블에 레코드 저장 및 관련 OrderItem들과의 영속성 전이(Cascade)
 */
@Entity
@Table(name = "orders")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Getter
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * User who placed this order.
     * 
     * <p>
     * This field is required and cannot be null.
     * All orders must be associated with a user as the owner.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Products in this order.
     * 
     * <p>
     * This field contains all products included in this order.
     * Each OrderItem represents one product with its quantity and price.
     * When an order is deleted, all its order items are also deleted (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> orderItems = new ArrayList<>();

    /**
     * Total price of the order.
     * 
     * <p>
     * This represents the total amount paid for this order.
     * It is calculated as the sum of all order items (quantity * price).
     * Stored as a field for performance and query optimization.
     */
    @Column(name = "total_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPrice;

    /**
     * Current order status.
     * 
     * <p>
     * Represents the current state in the order lifecycle.
     * Default value is PENDING when an order is first created.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    /**
     * Time when the order was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the order was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Adds an order item to this order.
     * 
     * <p>
     * This method manages the bidirectional relationship between Order and
     * OrderItem.
     * It sets the order reference on the OrderItem and adds it to the orderItems
     * list.
     * 
     * @param orderItem OrderItem to add (must not be null)
     */
    public void addOrderItem(OrderItem orderItem) {
        orderItems.add(orderItem);
        orderItem.setOrder(this);
    }

    /**
     * Updates the order status.
     * 
     * @param status New status to set (must not be null)
     */
    public void updateStatus(OrderStatus status) {
        this.status = status;
    }
}