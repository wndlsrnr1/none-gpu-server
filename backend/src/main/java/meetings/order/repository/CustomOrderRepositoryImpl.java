package meetings.order.repository;

import com.querydsl.jpa.JPQLQuery;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.entity.QOrder;
import meetings.order.entity.QOrderItem;
import meetings.product.entity.QProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

import java.util.List;

/**
 * QueryDSL을 사용한 CustomOrderRepository의 구현체입니다.
 * Implementation of CustomOrderRepository using QueryDSL.
 *
 * <p>
 * 맥락: 표준 JpaRepository로 처리하기 어려운 복잡한 동적 쿼리나 페치 조인(Fetch Join)을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 상태별 상세 정보(주문 항목, 상품 포함) 검색</li>
 *   <li>전체 주문 목록의 상세 정보 페이징 조회</li>
 *   <li>N+1 문제 방지를 위한 페치 조인 최적화</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> CustomOrderRepositoryImpl -> QueryDSL -> Database
 *
 * <p>
 * 부작용: 데이터베이스 읽기 쿼리 실행
 */
public class CustomOrderRepositoryImpl extends QuerydslRepositorySupport implements CustomOrderRepository {

    private final QOrder order = QOrder.order;
    private final QOrderItem orderItem = QOrderItem.orderItem;
    private final QProduct product = QProduct.product;

    public CustomOrderRepositoryImpl() {
        super(Order.class);
    }

    @Override
    public Page<Order> findByStatusWithOrderItems(OrderStatus status, Pageable pageable) {
        JPQLQuery<Order> query = from(order)
                .leftJoin(order.user).fetchJoin()
                .leftJoin(order.orderItems, orderItem).fetchJoin()
                .leftJoin(orderItem.product, product).fetchJoin()
                .where(order.status.eq(status));

        // Note: fetchJoin with pagination in collection relationships (OneToMany)
        // usually causes warning: "firstResult/maxResults specified with collection
        // fetch; applying in memory!"
        // However, for admin detail views or controlled lists, this is often the
        // intended behavior to fetch full graph.
        // If the number of orders is large, separate queries (batch fetch) is better,
        // but this method specifically requests "WithOrderItems".

        List<Order> results = getQuerydsl().applyPagination(pageable, query).fetch();
        long totalCount = query.fetchCount();

        return new PageImpl<>(results, pageable, totalCount);
    }

    @Override
    public Page<Order> findAllWithOrderItems(Pageable pageable) {
        JPQLQuery<Order> query = from(order)
                .leftJoin(order.user).fetchJoin()
                .leftJoin(order.orderItems, orderItem).fetchJoin()
                .leftJoin(orderItem.product, product).fetchJoin();

        List<Order> results = getQuerydsl().applyPagination(pageable, query).fetch();
        long totalCount = query.fetchCount();

        return new PageImpl<>(results, pageable, totalCount);
    }
}
