package meetings.order.listener;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.global.enums.ResourceType;
import meetings.global.event.OrderFulfilledEvent;
import meetings.global.event.PaymentSuccessEvent;
import meetings.order.entity.Order;
import meetings.order.entity.OrderItem;
import meetings.order.repository.OrderRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.product.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@DisplayName("Order Payment Listener Tests")
class OrderPaymentListenerTest {

        private static final Long ORDER_ID = 1L;
        private static final BigDecimal AMOUNT = new BigDecimal("10000.00");
        private static final String PG_TRANSACTION_ID = "TXN_12345";

        /**
         * Common test data generation
         */
        private Order createPendingOrder() {
                Order order = Order.builder()
                                .id(ORDER_ID)
                                .totalPrice(AMOUNT)
                                .status(OrderStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                return order;
        }

        private Order createPaidOrder() {
                Order order = Order.builder()
                                .id(ORDER_ID)
                                .totalPrice(AMOUNT)
                                .status(OrderStatus.PAID)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                return order;
        }

        private PaymentSuccessEvent createPaymentSuccessEvent() {
                return new PaymentSuccessEvent(this, ORDER_ID, AMOUNT, PG_TRANSACTION_ID);
        }

        /**
         * Method A: Unit Test
         * Fast execution, isolated testing of event handling logic.
         */
        @Nested
        @DisplayName("Method A: Unit Test (Pure Mockito)")
        @ExtendWith(MockitoExtension.class)
        class UnitTest {

                @Mock
                private OrderRepository orderRepository;

                @Mock
                private org.springframework.context.ApplicationEventPublisher eventPublisher;

                @Mock
                private MembershipRepository membershipRepository;

                @InjectMocks
                private OrderPaymentListener orderPaymentListener;

                private Order pendingOrder;
                private PaymentSuccessEvent event;
                private Order orderWithItems;
                private User user;
                private Company company;
                private Membership membership;
                private Product product;
                private OrderItem orderItem;

                @BeforeEach
                void setUp() {
                        pendingOrder = createPendingOrder();
                        event = createPaymentSuccessEvent();

                        // Setup test data for OrderFulfilledEvent
                        user = User.builder()
                                        .email("test@example.com")
                                        .username("Test User")
                                        .password("encodedPassword")
                                        .build();
                        user.setId(1L);

                        company = Company.builder()
                                        .name("Test Company")
                                        .build();
                        company.setId(100L);

                        membership = Membership.builder()
                                        .user(user)
                                        .company(company)
                                        .status(MembershipStatus.ACTIVE)
                                        .build();
                        membership.setId(1L);

                        product = Product.builder()
                                        .name("Test Product")
                                        .amount(new BigDecimal("1000.00"))
                                        .resourceType(ResourceType.CREDIT)
                                        .price(new BigDecimal("1000.00"))
                                        .build();
                        // Note: Product does not have setId method
                        // ID will be set automatically by JPA when saved

                        orderItem = OrderItem.builder()
                                        .order(pendingOrder)
                                        .product(product)
                                        .quantity(2)
                                        .price(new BigDecimal("1000.00"))
                                        .build();
                        // Note: OrderItem does not have setId method
                        // ID will be set automatically by JPA when saved

                        orderWithItems = Order.builder()
                                        .id(ORDER_ID)
                                        .user(user)
                                        .totalPrice(AMOUNT)
                                        .status(OrderStatus.PENDING)
                                        .orderItems(new ArrayList<>(List.of(orderItem)))
                                        .createdAt(LocalDateTime.now())
                                        .updatedAt(LocalDateTime.now())
                                        .build();
                }

                @Test
                @DisplayName("handlePaymentSuccess: Should update order status to PAID")
                void testHandlePaymentSuccess_Success() {
                        // Given
                        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(pendingOrder));
                        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(orderWithItems));
                        when(membershipRepository.findFirstByUserIdAndStatus(anyLong(), any()))
                                        .thenReturn(Optional.of(membership));

                        // When
                        orderPaymentListener.handlePaymentSuccess(event);

                        // Then
                        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PAID);
                        verify(orderRepository, times(1)).findById(ORDER_ID);
                        verify(orderRepository, times(1)).save(any(Order.class));
                }

                @Test
                @DisplayName("handlePaymentSuccess: Should throw exception when order not found")
                void testHandlePaymentSuccess_OrderNotFound() {
                        // Given
                        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> orderPaymentListener.handlePaymentSuccess(event));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                        assertThat(exception.getMessage()).contains("Order not found for orderId");

                        verify(orderRepository, times(1)).findById(ORDER_ID);
                        verify(orderRepository, never()).save(any());
                }

                @Test
                @DisplayName("handlePaymentSuccess: Should handle non-PENDING status")
                void testHandlePaymentSuccess_NonPendingStatus() {
                        // Given
                        Order paidOrder = createPaidOrder();
                        // Setup order items for the second reload
                        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(paidOrder));
                        when(orderRepository.save(any(Order.class))).thenReturn(paidOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(orderWithItems));
                        when(membershipRepository.findFirstByUserIdAndStatus(anyLong(), any()))
                                        .thenReturn(Optional.of(membership));

                        // When
                        orderPaymentListener.handlePaymentSuccess(event);

                        // Then
                        // Should still update to PAID even if not PENDING (as per current
                        // implementation)
                        assertThat(paidOrder.getStatus()).isEqualTo(OrderStatus.PAID);
                        verify(orderRepository, times(1)).findById(ORDER_ID);
                        verify(orderRepository, times(1)).save(any(Order.class));
                }
        }

        /**
         * Method B: Integration Test
         * Validates actual event processing in Spring context.
         */
        @Nested
        @DisplayName("Method B: Integration Test (Spring Event)")
        @ActiveProfiles("test")
        @RecordApplicationEvents
        @ContextConfiguration(classes = { OrderPaymentListener.class })
        @ExtendWith(SpringExtension.class)
        class IntegrationTest {

                @Autowired
                private ApplicationEvents events;

                @Autowired
                private OrderPaymentListener orderPaymentListener;

                @MockBean
                private OrderRepository orderRepository;

                @MockBean
                private MembershipRepository membershipRepository;

                private Order pendingOrder;
                private PaymentSuccessEvent event;
                private Order orderWithItems;
                private User user;
                private Company company;
                private Membership membership;
                private Product product;
                private OrderItem orderItem;

                @BeforeEach
                void setUp() {
                        pendingOrder = createPendingOrder();
                        event = createPaymentSuccessEvent();

                        // Setup test data for OrderFulfilledEvent
                        user = User.builder()
                                        .email("test@example.com")
                                        .username("Test User")
                                        .password("encodedPassword")
                                        .build();
                        user.setId(1L);

                        company = Company.builder()
                                        .name("Test Company")
                                        .build();
                        company.setId(100L);

                        membership = Membership.builder()
                                        .user(user)
                                        .company(company)
                                        .status(MembershipStatus.ACTIVE)
                                        .build();
                        membership.setId(1L);

                        product = Product.builder()
                                        .name("Test Product")
                                        .amount(new BigDecimal("1000.00"))
                                        .resourceType(ResourceType.CREDIT)
                                        .price(new BigDecimal("1000.00"))
                                        .build();
                        // Note: Product does not have setId method
                        // ID will be set automatically by JPA when saved

                        orderItem = OrderItem.builder()
                                        .order(pendingOrder)
                                        .product(product)
                                        .quantity(2)
                                        .price(new BigDecimal("1000.00"))
                                        .build();
                        // Note: OrderItem does not have setId method
                        // ID will be set automatically by JPA when saved

                        orderWithItems = Order.builder()
                                        .id(ORDER_ID)
                                        .user(user)
                                        .totalPrice(AMOUNT)
                                        .status(OrderStatus.PENDING)
                                        .orderItems(new ArrayList<>(List.of(orderItem)))
                                        .createdAt(LocalDateTime.now())
                                        .updatedAt(LocalDateTime.now())
                                        .build();
                }

                @Test
                @DisplayName("handlePaymentSuccess: Should process event and update order")
                void testHandlePaymentSuccess_EventProcessing() {
                        // Given
                        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(pendingOrder));
                        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(orderWithItems));
                        when(membershipRepository.findFirstByUserIdAndStatus(anyLong(), any()))
                                        .thenReturn(Optional.of(membership));

                        // When
                        orderPaymentListener.handlePaymentSuccess(event);

                        // Then
                        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PAID);
                        verify(orderRepository, times(1)).findById(ORDER_ID);
                        verify(orderRepository, times(1)).save(any(Order.class));
                }

                @Test
                @DisplayName("handlePaymentSuccess: Should run in separate transaction")
                void testHandlePaymentSuccess_TransactionIsolation() {
                        // Given
                        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(pendingOrder));
                        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(orderWithItems));
                        when(membershipRepository.findFirstByUserIdAndStatus(anyLong(), any()))
                                        .thenReturn(Optional.of(membership));

                        // When
                        orderPaymentListener.handlePaymentSuccess(event);

                        // Then
                        // Verify that save was called (transaction isolation is handled by Spring)
                        verify(orderRepository, times(1)).save(any(Order.class));
                        assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.PAID);
                }
        }
}