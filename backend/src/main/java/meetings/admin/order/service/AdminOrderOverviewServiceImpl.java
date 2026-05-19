package meetings.admin.order.service;

import meetings.admin.order.service.model.AdminFailedOrderItemDto;
import meetings.admin.order.service.model.AdminOrderOverviewDto;
import meetings.admin.order.service.model.AdminOrderTodayMetricsDto;
import meetings.admin.order.service.model.AdminOrderTrendPointDto;
import meetings.admin.order.service.model.AdminRecentOrderItemDto;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class AdminOrderOverviewServiceImpl implements AdminOrderOverviewService {

    private static final int TREND_DAYS = 30;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final List<OrderStatus> FAILED_QUEUE_STATUSES = List.of(OrderStatus.FAILED, OrderStatus.CANCELLED);

    private final OrderRepository orderRepository;
    private final Clock clock;

    @Autowired
    public AdminOrderOverviewServiceImpl(OrderRepository orderRepository) {
        this(orderRepository, Clock.systemDefaultZone());
    }

    AdminOrderOverviewServiceImpl(OrderRepository orderRepository, Clock clock) {
        this.orderRepository = orderRepository;
        this.clock = clock;
    }

    @Override
    public AdminOrderOverviewDto getOverview() {
        LocalDate today = LocalDate.now(clock);
        List<LocalDate> dates = createTrendDates(today);
        LocalDateTime trendStart = dates.get(0).atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        List<Order> trendOrders = orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                trendStart,
                tomorrowStart);

        return new AdminOrderOverviewDto(
                LocalDateTime.now(clock),
                buildTodayMetrics(today, trendOrders),
                buildTrends(dates, trendOrders),
                orderRepository.findTop5ByStatusInOrderByUpdatedAtDesc(FAILED_QUEUE_STATUSES).stream()
                        .map(this::toFailedOrderItem)
                        .toList(),
                orderRepository.findTop5ByOrderByCreatedAtDesc().stream()
                        .map(this::toRecentOrderItem)
                        .toList());
    }

    private AdminOrderTodayMetricsDto buildTodayMetrics(LocalDate today, List<Order> trendOrders) {
        List<Order> todayOrders = trendOrders.stream()
                .filter(order -> order.getCreatedAt().toLocalDate().isEqual(today))
                .toList();
        BigDecimal paidRevenue = todayOrders.stream()
                .filter(order -> isPaidOrder(order.getStatus()))
                .map(Order::getTotalPrice)
                .reduce(ZERO, BigDecimal::add);

        return new AdminOrderTodayMetricsDto(todayOrders.size(), paidRevenue);
    }

    private List<AdminOrderTrendPointDto> buildTrends(List<LocalDate> dates, List<Order> orders) {
        Map<LocalDate, List<Order>> ordersByDate = groupByDate(orders, order -> order.getCreatedAt().toLocalDate());
        return dates.stream()
                .map(date -> toTrendPoint(date, ordersByDate.getOrDefault(date, List.of())))
                .toList();
    }

    private AdminOrderTrendPointDto toTrendPoint(LocalDate date, List<Order> orders) {
        BigDecimal paidRevenue = orders.stream()
                .filter(order -> isPaidOrder(order.getStatus()))
                .map(Order::getTotalPrice)
                .reduce(ZERO, BigDecimal::add);
        long failedOrCancelledCount = orders.stream()
                .filter(order -> isFailedOrCancelledOrder(order.getStatus()))
                .count();

        return new AdminOrderTrendPointDto(date, orders.size(), paidRevenue, failedOrCancelledCount);
    }

    private AdminFailedOrderItemDto toFailedOrderItem(Order order) {
        return new AdminFailedOrderItemDto(
                order.getId(),
                order.getUser().getEmail(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getUpdatedAt());
    }

    private AdminRecentOrderItemDto toRecentOrderItem(Order order) {
        return new AdminRecentOrderItemDto(
                order.getId(),
                order.getUser().getEmail(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt());
    }

    private List<LocalDate> createTrendDates(LocalDate today) {
        return IntStream.range(0, TREND_DAYS)
                .mapToObj(index -> today.minusDays(TREND_DAYS - 1L - index))
                .toList();
    }

    private <T> Map<LocalDate, List<T>> groupByDate(List<T> values, Function<T, LocalDate> dateExtractor) {
        return values.stream()
                .collect(Collectors.groupingBy(dateExtractor));
    }

    private boolean isPaidOrder(OrderStatus status) {
        return OrderStatus.PAID == status || OrderStatus.FULFILLED == status;
    }

    private boolean isFailedOrCancelledOrder(OrderStatus status) {
        return OrderStatus.FAILED == status || OrderStatus.CANCELLED == status;
    }
}
