package meetings.wallet.listener;

import meetings.global.enums.ResourceType;
import meetings.global.event.OrderFulfilledEvent;
import meetings.wallet.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("Wallet Fulfillment Listener Tests")
class WalletFulfillmentListenerTest {

    private static final Long ORDER_ID = 1L;
    private static final Long COMPANY_ID = 100L;
    private static final BigDecimal CREDIT_AMOUNT = new BigDecimal("1000.00");
    private static final BigDecimal STORAGE_AMOUNT = new BigDecimal("1073741824.00"); // 1GB

    /**
     * Common test data generation
     */
    private OrderFulfilledEvent createOrderFulfilledEventWithCredit() {
        List<OrderFulfilledEvent.OrderResource> resources = new ArrayList<>();
        resources.add(new OrderFulfilledEvent.OrderResource(ResourceType.CREDIT, CREDIT_AMOUNT));
        return new OrderFulfilledEvent(this, ORDER_ID, COMPANY_ID, resources);
    }

    private OrderFulfilledEvent createOrderFulfilledEventWithStorage() {
        List<OrderFulfilledEvent.OrderResource> resources = new ArrayList<>();
        resources.add(new OrderFulfilledEvent.OrderResource(ResourceType.STORAGE_BYTE, STORAGE_AMOUNT));
        return new OrderFulfilledEvent(this, ORDER_ID, COMPANY_ID, resources);
    }

    private OrderFulfilledEvent createOrderFulfilledEventWithMixedResources() {
        List<OrderFulfilledEvent.OrderResource> resources = new ArrayList<>();
        resources.add(new OrderFulfilledEvent.OrderResource(ResourceType.CREDIT, CREDIT_AMOUNT));
        resources.add(new OrderFulfilledEvent.OrderResource(ResourceType.STORAGE_BYTE, STORAGE_AMOUNT));
        return new OrderFulfilledEvent(this, ORDER_ID, COMPANY_ID, resources);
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
        private WalletService walletService;

        @InjectMocks
        private WalletFulfillmentListener walletFulfillmentListener;

        private OrderFulfilledEvent event;

        @BeforeEach
        void setUp() {
            event = createOrderFulfilledEventWithCredit();
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should add credit when CREDIT resource is provided")
        void testHandleOrderFulfilled_AddCredit() {
            // Given
            OrderFulfilledEvent creditEvent = createOrderFulfilledEventWithCredit();
            doNothing().when(walletService).addCredit(anyLong(), any(BigDecimal.class), anyLong(), anyString());

            // When
            walletFulfillmentListener.handleOrderFulfilled(creditEvent);

            // Then
            ArgumentCaptor<Long> companyIdCaptor = ArgumentCaptor.forClass(Long.class);
            ArgumentCaptor<BigDecimal> amountCaptor = ArgumentCaptor.forClass(BigDecimal.class);
            ArgumentCaptor<Long> orderIdCaptor = ArgumentCaptor.forClass(Long.class);
            ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);

            verify(walletService, times(1)).addCredit(
                    companyIdCaptor.capture(),
                    amountCaptor.capture(),
                    orderIdCaptor.capture(),
                    descriptionCaptor.capture());

            assertThat(companyIdCaptor.getValue()).isEqualTo(COMPANY_ID);
            assertThat(amountCaptor.getValue()).isEqualByComparingTo(CREDIT_AMOUNT);
            assertThat(orderIdCaptor.getValue()).isEqualTo(ORDER_ID);
            assertThat(descriptionCaptor.getValue()).contains("Purchased");
            assertThat(descriptionCaptor.getValue()).contains(CREDIT_AMOUNT.toString());
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should add storage when STORAGE_BYTE resource is provided")
        void testHandleOrderFulfilled_AddStorage() {
            // Given
            OrderFulfilledEvent storageEvent = createOrderFulfilledEventWithStorage();
            doNothing().when(walletService).addStorage(anyLong(), any(BigDecimal.class), any(LocalDateTime.class),
                    anyLong(), anyString());

            // When
            walletFulfillmentListener.handleOrderFulfilled(storageEvent);

            // Then
            ArgumentCaptor<Long> companyIdCaptor = ArgumentCaptor.forClass(Long.class);
            ArgumentCaptor<BigDecimal> amountCaptor = ArgumentCaptor.forClass(BigDecimal.class);
            ArgumentCaptor<LocalDateTime> expiresAtCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
            ArgumentCaptor<Long> orderIdCaptor = ArgumentCaptor.forClass(Long.class);
            ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);

            verify(walletService, times(1)).addStorage(
                    companyIdCaptor.capture(),
                    amountCaptor.capture(),
                    expiresAtCaptor.capture(),
                    orderIdCaptor.capture(),
                    descriptionCaptor.capture());

            assertThat(companyIdCaptor.getValue()).isEqualTo(COMPANY_ID);
            assertThat(amountCaptor.getValue()).isEqualByComparingTo(STORAGE_AMOUNT);
            assertThat(expiresAtCaptor.getValue()).isNotNull();
            assertThat(expiresAtCaptor.getValue()).isAfter(LocalDateTime.now());
            assertThat(orderIdCaptor.getValue()).isEqualTo(ORDER_ID);
            assertThat(descriptionCaptor.getValue()).contains("Purchased");
            assertThat(descriptionCaptor.getValue()).contains(STORAGE_AMOUNT.toString());
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should process both CREDIT and STORAGE_BYTE resources")
        void testHandleOrderFulfilled_MixedResources() {
            // Given
            OrderFulfilledEvent mixedEvent = createOrderFulfilledEventWithMixedResources();
            doNothing().when(walletService).addCredit(anyLong(), any(BigDecimal.class), anyLong(), anyString());
            doNothing().when(walletService).addStorage(anyLong(), any(BigDecimal.class), any(LocalDateTime.class),
                    anyLong(), anyString());

            // When
            walletFulfillmentListener.handleOrderFulfilled(mixedEvent);

            // Then
            verify(walletService, times(1)).addCredit(eq(COMPANY_ID), eq(CREDIT_AMOUNT), eq(ORDER_ID), anyString());
            verify(walletService, times(1)).addStorage(eq(COMPANY_ID), eq(STORAGE_AMOUNT), any(LocalDateTime.class),
                    eq(ORDER_ID), anyString());
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should throw exception when WalletService fails")
        void testHandleOrderFulfilled_WalletServiceFailure() {
            // Given
            OrderFulfilledEvent creditEvent = createOrderFulfilledEventWithCredit();
            doThrow(new RuntimeException("Wallet service error"))
                    .when(walletService).addCredit(anyLong(), any(BigDecimal.class), anyLong(), anyString());

            // When & Then
            RuntimeException exception = assertThrows(RuntimeException.class,
                    () -> walletFulfillmentListener.handleOrderFulfilled(creditEvent));

            assertThat(exception.getMessage()).contains("Wallet service error");
            verify(walletService, times(1)).addCredit(anyLong(), any(BigDecimal.class), anyLong(), anyString());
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
    @ContextConfiguration(classes = { WalletFulfillmentListener.class })
    @ExtendWith(SpringExtension.class)
    class IntegrationTest {

        @Autowired
        private ApplicationEvents events;

        @Autowired
        private WalletFulfillmentListener walletFulfillmentListener;

        @MockBean
        private WalletService walletService;

        private OrderFulfilledEvent event;

        @BeforeEach
        void setUp() {
            event = createOrderFulfilledEventWithCredit();
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should process event and call WalletService")
        void testHandleOrderFulfilled_EventProcessing() {
            // Given
            doNothing().when(walletService).addCredit(anyLong(), any(BigDecimal.class), anyLong(), anyString());

            // When
            walletFulfillmentListener.handleOrderFulfilled(event);

            // Then
            verify(walletService, times(1)).addCredit(eq(COMPANY_ID), eq(CREDIT_AMOUNT), eq(ORDER_ID), anyString());
        }

        @Test
        @DisplayName("handleOrderFulfilled: Should process storage with expiration date")
        void testHandleOrderFulfilled_StorageWithExpiration() {
            // Given
            OrderFulfilledEvent storageEvent = createOrderFulfilledEventWithStorage();
            doNothing().when(walletService).addStorage(anyLong(), any(BigDecimal.class), any(LocalDateTime.class),
                    anyLong(), anyString());

            // When
            walletFulfillmentListener.handleOrderFulfilled(storageEvent);

            // Then
            ArgumentCaptor<LocalDateTime> expiresAtCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
            verify(walletService, times(1)).addStorage(
                    eq(COMPANY_ID),
                    eq(STORAGE_AMOUNT),
                    expiresAtCaptor.capture(),
                    eq(ORDER_ID),
                    anyString());

            LocalDateTime expiresAt = expiresAtCaptor.getValue();
            assertThat(expiresAt).isNotNull();
            assertThat(expiresAt).isAfter(LocalDateTime.now());
            assertThat(expiresAt).isBefore(LocalDateTime.now().plusDays(31)); // Should be around 30 days
        }
    }
}
