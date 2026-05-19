package meetings.admin.order.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.global.enums.ResourceType;
import meetings.order.entity.Order;
import meetings.order.entity.OrderItem;
import meetings.order.repository.OrderRepository;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemDto;
import meetings.product.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@DisplayName("Admin Order Service Tests")
@ExtendWith(MockitoExtension.class)
class AdminOrderServiceTest {

        private static final Long ORDER_ID = 1L;
        private static final Long USER_ID = 1L;
        private static final Long PRODUCT_ID = 1L;
        private static final BigDecimal TOTAL_PRICE = new BigDecimal("10000.00");

        @Mock
        private OrderRepository orderRepository;

        @InjectMocks
        private AdminOrderServiceImpl adminOrderService;

        private User user;
        private Product product;
        private Order order;
        private OrderItem orderItem;

        @BeforeEach
        void setUp() {
                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("encodedPassword")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setId(USER_ID);

                product = Product.builder()
                                .name("Test Product")
                                .amount(new BigDecimal("100"))
                                .price(TOTAL_PRICE)
                                .resourceType(ResourceType.CREDIT)
                                .build();
                // Use reflection to set ID for testing
                try {
                        java.lang.reflect.Field idField = Product.class.getDeclaredField("id");
                        idField.setAccessible(true);
                        idField.set(product, PRODUCT_ID);
                } catch (Exception e) {
                        throw new RuntimeException(e);
                }

                order = Order.builder()
                                .user(user)
                                .totalPrice(TOTAL_PRICE)
                                .status(OrderStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                // Use reflection to set ID for testing
                try {
                        java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
                        idField.setAccessible(true);
                        idField.set(order, ORDER_ID);
                } catch (Exception e) {
                        throw new RuntimeException(e);
                }

                orderItem = OrderItem.builder()
                                .product(product)
                                .quantity(1)
                                .price(TOTAL_PRICE)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                // Use reflection to set ID for testing
                try {
                        java.lang.reflect.Field idField = OrderItem.class.getDeclaredField("id");
                        idField.setAccessible(true);
                        idField.set(orderItem, 1L);
                } catch (Exception e) {
                        throw new RuntimeException(e);
                }

                order.addOrderItem(orderItem);
        }

        @Test
        @DisplayName("getOrder: Should return order DTO successfully")
        void testGetOrder_Success() {
                // Given
                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(order));

                // When
                OrderDto result = adminOrderService.getOrder(ORDER_ID);

                // Then
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(ORDER_ID);
                assertThat(result.getTotalPrice()).isEqualTo(TOTAL_PRICE);
                assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
                assertThat(result.getOrderItems()).hasSize(1);

                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("getOrder: Should throw exception when order not found")
        void testGetOrder_NotFound() {
                // Given
                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> adminOrderService.getOrder(ORDER_ID));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Order not found");

                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("listOrders: Should return orders with status filter")
        void testListOrders_WithStatus() {
                // Given
                Pageable pageable = PageRequest.of(0, 10);
                Page<Order> orderPage = new PageImpl<>(List.of(order), pageable, 1);

                when(orderRepository.findByStatusWithOrderItems(OrderStatus.PENDING, pageable))
                                .thenReturn(orderPage);

                // When
                Page<OrderDto> result = adminOrderService.listOrders(null, OrderStatus.PENDING, pageable);

                // Then
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getTotalElements()).isEqualTo(1);
                assertThat(result.getContent().get(0).getStatus()).isEqualTo(OrderStatus.PENDING);

                verify(orderRepository, times(1)).findByStatusWithOrderItems(OrderStatus.PENDING, pageable);
                verify(orderRepository, never()).findAllWithOrderItems(any(Pageable.class));
        }

        @Test
        @DisplayName("listOrders: Should return all orders without status filter")
        void testListOrders_WithoutStatus() {
                // Given
                Pageable pageable = PageRequest.of(0, 10);
                Page<Order> orderPage = new PageImpl<>(List.of(order), pageable, 1);

                when(orderRepository.findAllWithOrderItems(pageable)).thenReturn(orderPage);

                // When
                Page<OrderDto> result = adminOrderService.listOrders(null, null, pageable);

                // Then
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getTotalElements()).isEqualTo(1);

                verify(orderRepository, times(1)).findAllWithOrderItems(pageable);
                verify(orderRepository, never()).findByStatusWithOrderItems(any(), any(Pageable.class));
        }

        @Test
        @DisplayName("listOrders: Should support pagination")
        void testListOrders_Pagination() {
                // Given
                Pageable pageable = PageRequest.of(1, 5);
                Page<Order> orderPage = new PageImpl<>(List.of(order), pageable, 10);

                when(orderRepository.findAllWithOrderItems(pageable)).thenReturn(orderPage);

                // When
                Page<OrderDto> result = adminOrderService.listOrders(null, null, pageable);

                // Then
                assertThat(result).isNotNull();
                assertThat(result.getNumber()).isEqualTo(1);
                assertThat(result.getSize()).isEqualTo(5);
                assertThat(result.getTotalElements()).isEqualTo(10);
                assertThat(result.getTotalPages()).isEqualTo(2);

                verify(orderRepository, times(1)).findAllWithOrderItems(pageable);
        }

        @Test
        @DisplayName("updateOrderStatus: Should update order status successfully")
        void testUpdateOrderStatus_Success() {
                // Given
                OrderStatus newStatus = OrderStatus.PAID;
                Order updatedOrder = Order.builder()
                                .id(ORDER_ID)
                                .user(user)
                                .totalPrice(TOTAL_PRICE)
                                .status(newStatus)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                updatedOrder.addOrderItem(orderItem);

                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.of(order));
                when(orderRepository.save(any(Order.class))).thenReturn(updatedOrder);

                // When
                OrderDto result = adminOrderService.updateOrderStatus(ORDER_ID, newStatus);

                // Then
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(ORDER_ID);
                assertThat(result.getStatus()).isEqualTo(newStatus);

                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
                verify(orderRepository, times(1)).save(any(Order.class));
        }

        @Test
        @DisplayName("updateOrderStatus: Should throw exception when order not found")
        void testUpdateOrderStatus_NotFound() {
                // Given
                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> adminOrderService.updateOrderStatus(ORDER_ID, OrderStatus.PAID));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Order not found");

                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
                verify(orderRepository, never()).save(any());
        }
}