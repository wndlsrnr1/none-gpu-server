package meetings.order.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.global.event.OrderFulfilledEvent;
import meetings.global.event.PaymentSuccessEvent;
import meetings.order.entity.Order;
import meetings.order.entity.OrderItem;
import meetings.order.repository.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 결제 성공 이벤트를 수신하여 주문 상태를 업데이트하는 리스너입니다.
 * Event listener for PaymentSuccessEvent.
 *
 * <p>
 * 맥락: 결제 서비스에서 결제가 완료되면 발행되는 이벤트를 수신하여 주문 도메인의 후속 작업을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 성공 시 관련 주문 상태를 PAID로 변경</li>
 *   <li>주문 완료 이벤트(OrderFulfilledEvent) 발행을 통한 지갑(Wallet) 자원 지급 유도</li>
 *   <li>사용자의 활성 멤버십을 통해 회사(Company) ID 식별</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentSuccessEvent -> Order (Status Update) -> OrderFulfilledEvent (Publish)
 *
 * <p>
 * 부작용: 주문 상태 DB 업데이트 및 자원 지급 이벤트 발행
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPaymentListener {

        private final OrderRepository orderRepository;
        private final ApplicationEventPublisher eventPublisher;
        private final MembershipRepository membershipRepository;

        /**
         * Handles PaymentSuccessEvent and updates order status to PAID.
         * 
         * <p>
         * This method is called after the payment transaction is committed.
         * It runs in a separate transaction to ensure consistency.
         * 
         * @param event PaymentSuccessEvent containing orderId, amount, and
         *              pgTransactionId
         */
        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        @Async
        public void handlePaymentSuccess(PaymentSuccessEvent event) {
                log.info("Processing PaymentSuccessEvent for orderId: {}", event.getOrderId());

                // Find the order by orderId
                Order order = orderRepository.findById(event.getOrderId())
                                .orElseThrow(() -> {
                                        log.error("Order not found for orderId: {}", event.getOrderId());
                                        return new ClientException(ErrorCode.NOT_FOUND,
                                                        "Order not found for orderId: " + event.getOrderId());
                                });

                // Validate order status (should be PENDING)
                if (order.getStatus() != OrderStatus.PENDING) {
                        log.warn("Order {} is not in PENDING status. Current status: {}",
                                        event.getOrderId(), order.getStatus());
                        // Optionally throw exception or handle differently based on business rules
                        // For now, we allow updating non-PENDING orders to PAID as well
                }

                // Update order status to PAID
                order.updateStatus(OrderStatus.PAID);
                orderRepository.save(order);

                log.info("Order {} status updated to PAID", event.getOrderId());

                // Reload order with order items and products to prepare OrderFulfilledEvent
                Order orderWithItems = orderRepository.findWithOrderItemsById(event.getOrderId())
                                .orElseThrow(() -> {
                                        log.error("Order not found after update for orderId: {}", event.getOrderId());
                                        return new ClientException(ErrorCode.NOT_FOUND,
                                                        "Order not found after update for orderId: "
                                                                        + event.getOrderId());
                                });

                // Get company ID from user's active membership
                Long companyId = membershipRepository
                                .findFirstByUserIdAndStatus(orderWithItems.getUser().getId(), MembershipStatus.ACTIVE)
                                .orElseThrow(() -> {
                                        log.error("User does not have an active membership. userId: {}",
                                                        orderWithItems.getUser().getId());
                                        return new ClientException(ErrorCode.UNAUTHORIZED,
                                                        "User does not have an active membership. userId=%s"
                                                                        .formatted(orderWithItems.getUser().getId()));
                                })
                                .getCompany()
                                .getId();

                // Build resources list from order items
                List<OrderFulfilledEvent.OrderResource> resources = new ArrayList<>();
                for (OrderItem orderItem : orderWithItems.getOrderItems()) {
                        // Calculate total resource amount: product.amount * quantity
                        BigDecimal totalAmount = orderItem.getProduct().getAmount()
                                        .multiply(BigDecimal.valueOf(orderItem.getQuantity()));

                        resources.add(new OrderFulfilledEvent.OrderResource(
                                        orderItem.getProduct().getResourceType(),
                                        totalAmount));
                }

                // Publish OrderFulfilledEvent to trigger wallet resource grant
                OrderFulfilledEvent fulfilledEvent = new OrderFulfilledEvent(
                                this,
                                orderWithItems.getId(),
                                companyId,
                                resources);
                eventPublisher.publishEvent(fulfilledEvent);

                log.info("OrderFulfilledEvent published for orderId: {}, companyId: {}, resources: {}",
                                orderWithItems.getId(), companyId, resources.size());
        }
}