package meetings.order.repository;

import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Order 엔티티에 대한 리포지토리 인터페이스입니다.
 * Repository interface for Order entity.
 *
 * <p>
 * 맥락: 주문 정보의 영속성 관리를 담당하며, 표준 CRUD 및 사용자 정의 조회를 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 ID 기반 상세 정보(페치 조인 활용) 조회</li>
 *   <li>사용자별 주문 목록 및 상태별 주문 목록 조회</li>
 *   <li>회원 탈퇴 시 주문 정보의 사용자 연관 관계 해제(Native Query)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> OrderRepository -> Database
 *
 * <p>
 * 부작용: 데이터베이스 읽기/쓰기 쿼리 실행
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, CustomOrderRepository {

    /**
     * Finds an order by ID.
     * 
     * @param id Order ID (must not be null)
     * @return Optional containing Order if exists, empty Optional otherwise
     */
    Optional<Order> findById(Long id);

    /**
     * Finds an order by ID with user, order items, and products loaded.
     * 
     * <p>
     * This method uses @EntityGraph to eagerly load user, orderItems, and product
     * relationships.
     * Useful for admin operations where user and order item information is needed.
     * 
     * @param id Order ID (must not be null)
     * @return Optional containing Order with user, orderItems, and products loaded
     *         if exists,
     *         empty Optional otherwise
     */
    @EntityGraph(attributePaths = { "user", "orderItems", "orderItems.product" })
    Optional<Order> findWithOrderItemsById(Long id);

    /**
     * Finds all orders for a specific user.
     * 
     * @param userId User ID (must not be null)
     * @return List of orders for the user
     */
    List<Order> findByUserId(Long userId);

    /**
     * Finds all orders with a specific status.
     * 
     * @param status Order status (must not be null)
     * @return List of orders with the specified status
     */
    List<Order> findByStatus(OrderStatus status);

    List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = { "user" })
    List<Order> findTop5ByStatusInOrderByUpdatedAtDesc(List<OrderStatus> statuses);

    @EntityGraph(attributePaths = { "user" })
    List<Order> findTop5ByOrderByCreatedAtDesc();

    /**
     * Finds all orders with a specific status with pagination support.
     * 
     * @param status   Order status (must not be null)
     * @param pageable Pagination and sorting information (must not be null)
     * @return Page of orders with the specified status
     */
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /**
     * Finds all orders with pagination support.
     * 
     * @param pageable Pagination and sorting information (must not be null)
     * @return Page of orders
     */
    Page<Order> findAll(Pageable pageable);

    /**
     * Sets the user_id to NULL for all orders belonging to the specified user.
     * 
     * <p>
     * This method is used during user account deletion to break the foreign key
     * relationship before deleting the user.
     * Uses native query to directly update the database column.
     * 
     * @param userId User ID whose orders should have user_id set to NULL (must not be null)
     * @return Number of orders updated
     */
    @Modifying
    @Query(value = "UPDATE orders SET user_id = NULL WHERE user_id = :userId", nativeQuery = true)
    int setUserIdToNullByUserId(@Param("userId") Long userId);

    // Note: findByStatusWithOrderItems and findAllWithOrderItems are now in
    // CustomOrderRepository
}
