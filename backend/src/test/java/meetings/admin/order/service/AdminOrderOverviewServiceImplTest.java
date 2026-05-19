package meetings.admin.order.service;

import meetings.admin.order.service.model.AdminOrderOverviewDto;
import meetings.admin.order.service.model.AdminFailedOrderItemDto;
import meetings.admin.order.service.model.AdminRecentOrderItemDto;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminOrderOverviewServiceImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-12T03:15:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Mock
    private OrderRepository orderRepository;

    @Test
    void getOverviewReturnsTodayMetricsTrendQueueAndRecentOrders() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        LocalDateTime todayStart = LocalDateTime.of(2026, 5, 12, 0, 0);
        Order paidOrder = order(1L, "paid@example.com", OrderStatus.PAID, "10000", todayStart.plusHours(9), todayStart.plusHours(9));
        Order fulfilledOrder = order(2L, "fulfilled@example.com", OrderStatus.FULFILLED, "5000", todayStart.plusHours(10), todayStart.plusHours(10));
        Order failedYesterday = order(3L, "failed@example.com", OrderStatus.FAILED, "3000",
                LocalDateTime.of(2026, 5, 11, 18, 0), LocalDateTime.of(2026, 5, 11, 18, 30));

        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(paidOrder, fulfilledOrder, failedYesterday));
        when(orderRepository.findTop5ByStatusInOrderByUpdatedAtDesc(List.of(OrderStatus.FAILED, OrderStatus.CANCELLED)))
                .thenReturn(List.of(failedYesterday));
        when(orderRepository.findTop5ByOrderByCreatedAtDesc()).thenReturn(List.of(fulfilledOrder, paidOrder));

        AdminOrderOverviewService service = new AdminOrderOverviewServiceImpl(orderRepository, FIXED_CLOCK);
        AdminOrderOverviewDto overview = service.getOverview();

        assertThat(overview.today().orderCount()).isEqualTo(2L);
        assertThat(overview.today().paidRevenue()).isEqualByComparingTo("15000");
        assertThat(overview.trends()).hasSize(30);
        assertThat(overview.trends().get(0).date()).isEqualTo(LocalDate.of(2026, 4, 13));
        assertThat(overview.trends().get(28).failedOrCancelledCount()).isEqualTo(1L);
        assertThat(overview.trends().get(29).orderCount()).isEqualTo(2L);
        assertThat(overview.failedOrders()).extracting(AdminFailedOrderItemDto::userEmail)
                .containsExactly("failed@example.com");
        assertThat(overview.recentOrders()).extracting(AdminRecentOrderItemDto::userEmail)
                .containsExactly("fulfilled@example.com", "paid@example.com");
    }

    private Order order(
            Long id,
            String email,
            OrderStatus status,
            String totalPrice,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        Order order = mock(Order.class);
        meetings.accounts.entity.User user = mock(meetings.accounts.entity.User.class);
        when(user.getEmail()).thenReturn(email);
        when(order.getId()).thenReturn(id);
        when(order.getUser()).thenReturn(user);
        when(order.getStatus()).thenReturn(status);
        when(order.getTotalPrice()).thenReturn(new BigDecimal(totalPrice));
        when(order.getCreatedAt()).thenReturn(createdAt);
        when(order.getUpdatedAt()).thenReturn(updatedAt);
        return order;
    }
}
