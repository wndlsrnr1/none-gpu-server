package meetings.order.service;

import meetings.accounts.entity.User;
import meetings.order.service.model.OrderCreateRequestDto;
import meetings.order.service.model.OrderDto;

/**
 * 주문 비즈니스 로직을 처리하는 서비스 인터페이스입니다.
 * Service interface for Order business logic.
 *
 * <p>
 * 맥락: 주문 생성 및 관리와 관련된 도메인 서비스의 계약을 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>새로운 구매 주문 생성 인터페이스 제공</li>
 *   <li>주문 관련 핵심 비즈니스 유스케이스 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> OrderService -> ServiceImpl
 *
 * <p>
 * 부작용: 없음 (인터페이스 정의)
 */
public interface OrderService {

    /**
     * Creates a new order.
     * 
     * @param user       User entity creating the order (must not be null)
     * @param requestDto Order creation request DTO (must not be null)
     * @return OrderDto containing the created order information
     */
    OrderDto createOrder(User user, OrderCreateRequestDto requestDto);
}