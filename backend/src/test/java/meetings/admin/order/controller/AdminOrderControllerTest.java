package meetings.admin.order.controller;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.admin.order.controller.model.AdminOrderResponse;
import meetings.admin.order.controller.model.AdminOrderStatusUpdateRequest;
import meetings.admin.order.service.AdminOrderService;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@DisplayName("Admin Order Controller Tests")
@ExtendWith(MockitoExtension.class)
class AdminOrderControllerTest {

        private static final Long ORDER_ID = 1L;
        private static final Long USER_ID = 1L;
        private static final Long PRODUCT_ID = 1L;
        private static final BigDecimal TOTAL_PRICE = new BigDecimal("10000.00");

        @Mock
        private AdminOrderService adminOrderService;

        @Mock
        private OrderRepository orderRepository;

        @InjectMocks
        private AdminOrderController adminOrderController;

        private User user;
        private Product product;
        private OrderDto orderDto;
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

                OrderItemDto orderItemDto = OrderItemDto.builder()
                                .id(1L)
                                .productId(PRODUCT_ID)
                                .productName("Test Product")
                                .quantity(1)
                                .price(TOTAL_PRICE)
                                .build();

                orderDto = OrderDto.builder()
                                .id(ORDER_ID)
                                .userId(USER_ID)
                                .totalPrice(TOTAL_PRICE)
                                .orderItems(List.of(orderItemDto))
                                .status(OrderStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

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
        @DisplayName("getOrder: Should return order successfully")
        void testGetOrder_Success() {
                // Given
                when(adminOrderService.getOrder(ORDER_ID)).thenReturn(orderDto);
                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(java.util.Optional.of(order));

                // When
                RestResponse<AdminOrderResponse> response = adminOrderController.getOrder(ORDER_ID);

                // Then
                assertThat(response).isNotNull();
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getId()).isEqualTo(ORDER_ID);
                assertThat(response.getBody().getTotalPrice()).isEqualTo(TOTAL_PRICE);
                assertThat(response.getBody().getStatus()).isEqualTo(OrderStatus.PENDING);
                assertThat(response.getBody().getOrderItems()).hasSize(1);

                verify(adminOrderService, times(1)).getOrder(ORDER_ID);
                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("getOrder: Should throw exception when order not found")
        void testGetOrder_NotFound() {
                // Given
                when(adminOrderService.getOrder(ORDER_ID)).thenReturn(orderDto);
                when(orderRepository.findWithOrderItemsById(ORDER_ID)).thenReturn(java.util.Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> adminOrderController.getOrder(ORDER_ID));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Order not found");

                verify(adminOrderService, times(1)).getOrder(ORDER_ID);
                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("listOrders: Should return orders successfully")
        void testListOrders_Success() {
                // Given
                Pageable pageable = PageRequest.of(0, 10);
                Page<OrderDto> orderPage = new PageImpl<>(List.of(orderDto), pageable, 1);

                when(adminOrderService.listOrders(null, null, pageable)).thenReturn(orderPage);
                when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                .thenReturn(java.util.Optional.of(order));

                // When
                RestResponse<PageResponse<AdminOrderResponse>> response = adminOrderController.listOrders(
                                null, null, pageable);

                // Then
                assertThat(response).isNotNull();
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getCount()).isEqualTo(1);
                assertThat(response.getBody().getResults()).hasSize(1);
                assertThat(response.getBody().getResults().get(0).getId()).isEqualTo(ORDER_ID);

                verify(adminOrderService, times(1)).listOrders(null, null, pageable);
                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("listOrders: Should filter by status")
        void testListOrders_WithStatus() {
                // Given
                Pageable pageable = PageRequest.of(0, 10);
                Page<OrderDto> orderPage = new PageImpl<>(List.of(orderDto), pageable, 1);

                when(adminOrderService.listOrders(null, OrderStatus.PENDING, pageable))
                                .thenReturn(orderPage);
                when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                .thenReturn(java.util.Optional.of(order));

                // When
                RestResponse<PageResponse<AdminOrderResponse>> response = adminOrderController.listOrders(
                                null, OrderStatus.PENDING, pageable);

                // Then
                assertThat(response).isNotNull();
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getResults()).hasSize(1);
                assertThat(response.getBody().getResults().get(0).getStatus()).isEqualTo(OrderStatus.PENDING);

                verify(adminOrderService, times(1)).listOrders(null, OrderStatus.PENDING, pageable);
        }

        @Test
        @DisplayName("updateOrderStatus: Should update order status successfully")
        void testUpdateOrderStatus_Success() {
                // Given
                AdminOrderStatusUpdateRequest request = AdminOrderStatusUpdateRequest.builder()
                                .status(OrderStatus.PAID)
                                .build();

                OrderDto updatedOrderDto = OrderDto.builder()
                                .id(ORDER_ID)
                                .userId(USER_ID)
                                .totalPrice(TOTAL_PRICE)
                                .orderItems(orderDto.getOrderItems())
                                .status(OrderStatus.PAID)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                Order updatedOrder = Order.builder()
                                .user(user)
                                .totalPrice(TOTAL_PRICE)
                                .status(OrderStatus.PAID)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                // Use reflection to set ID for testing
                try {
                        java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
                        idField.setAccessible(true);
                        idField.set(updatedOrder, ORDER_ID);
                } catch (Exception e) {
                        throw new RuntimeException(e);
                }
                updatedOrder.addOrderItem(orderItem);

                when(adminOrderService.updateOrderStatus(ORDER_ID, OrderStatus.PAID))
                                .thenReturn(updatedOrderDto);
                when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                .thenReturn(java.util.Optional.of(updatedOrder));

                // When
                RestResponse<AdminOrderResponse> response = adminOrderController.updateOrderStatus(ORDER_ID, request);

                // Then
                assertThat(response).isNotNull();
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getId()).isEqualTo(ORDER_ID);
                assertThat(response.getBody().getStatus()).isEqualTo(OrderStatus.PAID);

                verify(adminOrderService, times(1)).updateOrderStatus(ORDER_ID, OrderStatus.PAID);
                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }

        @Test
        @DisplayName("updateOrderStatus: Should throw exception when order not found")
        void testUpdateOrderStatus_NotFound() {
                // Given
                AdminOrderStatusUpdateRequest request = AdminOrderStatusUpdateRequest.builder()
                                .status(OrderStatus.PAID)
                                .build();

                OrderDto updatedOrderDto = OrderDto.builder()
                                .id(ORDER_ID)
                                .userId(USER_ID)
                                .totalPrice(TOTAL_PRICE)
                                .orderItems(orderDto.getOrderItems())
                                .status(OrderStatus.PAID)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                when(adminOrderService.updateOrderStatus(ORDER_ID, OrderStatus.PAID))
                                .thenReturn(updatedOrderDto);
                when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                .thenReturn(java.util.Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> adminOrderController.updateOrderStatus(ORDER_ID, request));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Order not found");

                verify(adminOrderService, times(1)).updateOrderStatus(ORDER_ID, OrderStatus.PAID);
                verify(orderRepository, times(1)).findWithOrderItemsById(ORDER_ID);
        }
}