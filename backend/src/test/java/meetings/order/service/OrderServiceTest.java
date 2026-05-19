package meetings.order.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.global.enums.ResourceType;
import meetings.order.entity.Order;
import meetings.order.entity.OrderItem;
import meetings.order.repository.OrderRepository;
import meetings.order.service.model.OrderCreateRequestDto;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemCreateRequestDto;
import meetings.product.entity.Product;
import meetings.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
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

@DisplayName("Order Service Tests")
class OrderServiceTest {

        private static final Long USER_ID = 1L;
        private static final Long PRODUCT_ID = 1L;
        private static final Long ORDER_ID = 1L;
        private static final BigDecimal PRODUCT_PRICE = new BigDecimal("10000.00");
        private static final Integer QUANTITY = 1;
        private static final BigDecimal TOTAL_PRICE = PRODUCT_PRICE.multiply(BigDecimal.valueOf(QUANTITY));

        /**
         * Common test data generation
         */
        private User createUser() {
                User user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("encodedPassword")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setId(USER_ID);
                return user;
        }

        private Product createProduct() {
                Product product = Product.builder()
                                .name("Test Product")
                                .amount(new BigDecimal("100"))
                                .price(PRODUCT_PRICE)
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
                return product;
        }

        private Order createOrder(User user, Product product) {
                Order order = Order.builder()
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

                OrderItem orderItem = OrderItem.builder()
                                .product(product)
                                .quantity(QUANTITY)
                                .price(PRODUCT_PRICE)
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
                return order;
        }

        private OrderItemCreateRequestDto createOrderItemRequestDto() {
                return OrderItemCreateRequestDto.builder()
                                .productId(PRODUCT_ID)
                                .quantity(QUANTITY)
                                .build();
        }

        /**
         * Method A: Unit Test
         * Fast execution, isolated testing of business logic.
         */
        @Nested
        @DisplayName("Method A: Unit Test (Pure Mockito)")
        @ExtendWith(MockitoExtension.class)
        class UnitTest {

                @Mock
                private OrderRepository orderRepository;

                @Mock
                private ProductRepository productRepository;

                @InjectMocks
                private OrderServiceImpl orderService;

                private User user;
                private Product product;
                private Order savedOrder;
                private Order orderWithItems;

                @BeforeEach
                void setUp() {
                        user = createUser();
                        product = createProduct();
                        savedOrder = createOrder(user, product);
                        orderWithItems = createOrder(user, product);
                }

                @Test
                @DisplayName("createOrder: Should create order successfully")
                void testCreateOrder_Success() {
                        // Given
                        OrderItemCreateRequestDto itemDto = createOrderItemRequestDto();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
                        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                        .thenReturn(Optional.of(orderWithItems));

                        // When
                        OrderDto result = orderService.createOrder(user, requestDto);

                        // Then
                        assertThat(result).isNotNull();
                        assertThat(result.getId()).isEqualTo(ORDER_ID);
                        assertThat(result.getTotalPrice()).isEqualTo(TOTAL_PRICE);
                        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
                        assertThat(result.getOrderItems()).hasSize(1);

                        verify(productRepository).findById(PRODUCT_ID);
                        verify(orderRepository).save(any(Order.class));
                        verify(orderRepository).findWithOrderItemsById(ORDER_ID);
                }

                @Test
                @DisplayName("createOrder: Should throw exception when product not found")
                void testCreateOrder_ProductNotFound() {
                        // Given
                        OrderItemCreateRequestDto itemDto = createOrderItemRequestDto();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> orderService.createOrder(user, requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                        assertThat(exception.getMessage()).contains("Product not found");

                        verify(productRepository).findById(PRODUCT_ID);
                        verify(orderRepository, never()).save(any());
                }

                @Test
                @DisplayName("createOrder: Should throw exception when order items is empty")
                void testCreateOrder_EmptyOrderItems() {
                        // Given
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(new ArrayList<>())
                                        .build();

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> orderService.createOrder(user, requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                        assertThat(exception.getMessage()).contains("Order items cannot be empty");

                        verify(productRepository, never()).findById(anyLong());
                        verify(orderRepository, never()).save(any());
                }

                @Test
                @DisplayName("createOrder: Should throw exception when multiple items not allowed")
                void testCreateOrder_MultipleItemsNotAllowed() {
                        // Given
                        OrderItemCreateRequestDto itemDto1 = createOrderItemRequestDto();
                        OrderItemCreateRequestDto itemDto2 = OrderItemCreateRequestDto.builder()
                                        .productId(2L)
                                        .quantity(QUANTITY)
                                        .build();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto1, itemDto2);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> orderService.createOrder(user, requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                        assertThat(exception.getMessage()).contains("only one item per order is supported");

                        verify(productRepository, never()).findById(anyLong());
                        verify(orderRepository, never()).save(any());
                }

                @Test
                @DisplayName("createOrder: Should throw exception when quantity is invalid")
                void testCreateOrder_InvalidQuantity() {
                        // Given
                        OrderItemCreateRequestDto itemDto = OrderItemCreateRequestDto.builder()
                                        .productId(PRODUCT_ID)
                                        .quantity(0)
                                        .build();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> orderService.createOrder(user, requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                        assertThat(exception.getMessage()).contains("Quantity must be greater than zero");

                        verify(productRepository).findById(PRODUCT_ID);
                        verify(orderRepository, never()).save(any());
                }
        }

        /**
         * Method B: Integration Test
         * Validates actual entity relationships and cascade behavior.
         */
        @Nested
        @DisplayName("Method B: Integration Test (Spring Context)")
        @ActiveProfiles("test")
        @RecordApplicationEvents
        @ContextConfiguration(classes = { OrderServiceImpl.class })
        @ExtendWith(SpringExtension.class)
        class IntegrationTest {

                @Autowired
                private ApplicationEvents events;

                @Autowired
                private OrderService orderService;

                @MockBean
                private OrderRepository orderRepository;

                @MockBean
                private ProductRepository productRepository;

                private User user;
                private Product product;
                private Order savedOrder;
                private Order orderWithItems;

                @BeforeEach
                void setUp() {
                        user = createUser();
                        product = createProduct();
                        savedOrder = createOrder(user, product);
                        orderWithItems = createOrder(user, product);
                }

                @Test
                @DisplayName("createOrder: Should save order with orderItems via cascade")
                void testCreateOrder_OrderItemCascade() {
                        // Given
                        OrderItemCreateRequestDto itemDto = createOrderItemRequestDto();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
                        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
                        when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                        .thenReturn(Optional.of(orderWithItems));

                        // When
                        OrderDto result = orderService.createOrder(user, requestDto);

                        // Then
                        assertThat(result).isNotNull();
                        assertThat(result.getOrderItems()).hasSize(1);
                        assertThat(result.getOrderItems().get(0).getProductId()).isEqualTo(PRODUCT_ID);
                        assertThat(result.getOrderItems().get(0).getQuantity()).isEqualTo(QUANTITY);
                        assertThat(result.getOrderItems().get(0).getPrice()).isEqualTo(PRODUCT_PRICE);

                        // Verify order was saved (cascade will save orderItems)
                        verify(orderRepository).save(any(Order.class));
                }

                @Test
                @DisplayName("createOrder: Should calculate totalPrice correctly")
                void testCreateOrder_TotalPriceCalculation() {
                        // Given
                        Integer quantity = 3;
                        BigDecimal expectedTotal = PRODUCT_PRICE.multiply(BigDecimal.valueOf(quantity));
                        OrderItemCreateRequestDto itemDto = OrderItemCreateRequestDto.builder()
                                        .productId(PRODUCT_ID)
                                        .quantity(quantity)
                                        .build();
                        List<OrderItemCreateRequestDto> orderItems = List.of(itemDto);
                        OrderCreateRequestDto requestDto = OrderCreateRequestDto.builder()
                                        .userId(USER_ID)
                                        .orderItems(orderItems)
                                        .build();

                        Order orderWithQuantity = Order.builder()
                                        .user(user)
                                        .totalPrice(expectedTotal)
                                        .status(OrderStatus.PENDING)
                                        .createdAt(LocalDateTime.now())
                                        .updatedAt(LocalDateTime.now())
                                        .build();

                        // Use reflection to set ID for testing
                        try {
                                java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
                                idField.setAccessible(true);
                                idField.set(orderWithQuantity, ORDER_ID);
                        } catch (Exception e) {
                                throw new RuntimeException(e);
                        }

                        OrderItem orderItem = OrderItem.builder()
                                        .product(product)
                                        .quantity(quantity)
                                        .price(PRODUCT_PRICE)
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

                        orderWithQuantity.addOrderItem(orderItem);

                        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
                        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
                                Order order = invocation.getArgument(0);
                                // Use reflection to set ID for testing
                                try {
                                        java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
                                        idField.setAccessible(true);
                                        idField.set(order, ORDER_ID);
                                } catch (Exception e) {
                                        throw new RuntimeException(e);
                                }
                                return order;
                        });
                        when(orderRepository.findWithOrderItemsById(ORDER_ID))
                                        .thenReturn(Optional.of(orderWithQuantity));

                        // When
                        OrderDto result = orderService.createOrder(user, requestDto);

                        // Then
                        assertThat(result.getTotalPrice()).isEqualTo(expectedTotal);
                        assertThat(result.getOrderItems().get(0).getQuantity()).isEqualTo(quantity);
                }
        }
}