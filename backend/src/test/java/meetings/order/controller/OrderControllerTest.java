package meetings.order.controller;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.order.controller.model.OrderCreateRequest;
import meetings.order.controller.model.OrderItemCreateRequest;
import meetings.order.controller.model.OrderResponse;
import meetings.order.service.OrderService;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Order Controller Tests")
@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

        private static final Long USER_ID = 1L;
        private static final Long PRODUCT_ID = 1L;
        private static final Long ORDER_ID = 1L;
        private static final BigDecimal PRODUCT_PRICE = new BigDecimal("10000.00");
        private static final Integer QUANTITY = 1;

        @Mock
        private OrderService orderService;

        @Mock
        private UserRepository userRepository;

        @Mock
        private Authentication authentication;

        @InjectMocks
        private OrderController orderController;

        private OrderCreateRequest createRequest;
        private OrderDto orderDto;
        private User user;

        @BeforeEach
        void setUp() {
                OrderItemCreateRequest itemRequest = OrderItemCreateRequest.builder()
                                .productId(PRODUCT_ID)
                                .quantity(QUANTITY)
                                .build();

                createRequest = OrderCreateRequest.builder()
                                .orderItems(List.of(itemRequest))
                                .build();

                OrderItemDto orderItemDto = OrderItemDto.builder()
                                .id(1L)
                                .productId(PRODUCT_ID)
                                .productName("Test Product")
                                .quantity(QUANTITY)
                                .price(PRODUCT_PRICE)
                                .build();

                orderDto = OrderDto.builder()
                                .id(ORDER_ID)
                                .userId(USER_ID)
                                .totalPrice(PRODUCT_PRICE)
                                .orderItems(List.of(orderItemDto))
                                .status(OrderStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("encodedPassword")
                                .build();
                user.setId(USER_ID);

                Claims claims = mock(Claims.class);
                lenient().when(claims.get("user_id", Long.class)).thenReturn(USER_ID);
                lenient().when(authentication.getDetails()).thenReturn(claims);
        }

        @Test
        @DisplayName("createOrder: Should return 201 Created on success")
        void testCreateOrder_Success() {
                // Given
                when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
                when(orderService.createOrder(any(User.class), any())).thenReturn(orderDto);

                // When
                ResponseEntity<RestResponse<OrderResponse>> response = orderController.createOrder(
                                createRequest, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(ORDER_ID);
                assertThat(response.getBody().getBody().getTotalPrice()).isEqualTo(PRODUCT_PRICE);
                assertThat(response.getBody().getBody().getStatus()).isEqualTo(OrderStatus.PENDING);

                verify(orderService, times(1)).createOrder(any(User.class), any());
        }

        @Test
        @DisplayName("createOrder: Should propagate ClientException when user not found")
        void testCreateOrder_UserNotFound() {
                // Given
                when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

                // When & Then
                assertThrows(Exception.class,
                                () -> orderController.createOrder(createRequest, authentication));
        }

        @Test
        @DisplayName("createOrder: Should propagate ClientException when product not found")
        void testCreateOrder_ProductNotFound() {
                // Given
                when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
                when(orderService.createOrder(any(User.class), any()))
                                .thenThrow(new ClientException(ErrorCode.NOT_FOUND,
                                                "Product not found: " + PRODUCT_ID));

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> orderController.createOrder(createRequest, authentication));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Product not found");

                verify(orderService, times(1)).createOrder(any(User.class), any());
        }

}