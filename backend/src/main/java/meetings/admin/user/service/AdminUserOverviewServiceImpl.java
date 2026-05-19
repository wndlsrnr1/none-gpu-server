package meetings.admin.user.service;

import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.admin.user.service.model.AdminUserOverviewDto;
import meetings.admin.user.service.model.AdminUserTrendPointDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
public class AdminUserOverviewServiceImpl implements AdminUserOverviewService {

    private static final int TREND_DAYS = 30;

    private final UserRepository userRepository;
    private final Clock clock;

    @Autowired
    public AdminUserOverviewServiceImpl(UserRepository userRepository) {
        this(userRepository, Clock.systemDefaultZone());
    }

    AdminUserOverviewServiceImpl(UserRepository userRepository, Clock clock) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    public AdminUserOverviewDto getOverview() {
        LocalDate today = LocalDate.now(clock);
        List<LocalDate> dates = createTrendDates(today);
        LocalDateTime trendStart = dates.get(0).atStartOfDay();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        List<User> trendUsers = userRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                trendStart,
                tomorrowStart);

        return new AdminUserOverviewDto(
                LocalDateTime.now(clock),
                userRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(todayStart, tomorrowStart),
                userRepository.countByIsActiveFalse(),
                buildTrends(dates, trendUsers));
    }

    private List<AdminUserTrendPointDto> buildTrends(List<LocalDate> dates, List<User> users) {
        Map<LocalDate, List<User>> usersByDate = groupByDate(users, user -> user.getCreatedAt().toLocalDate());
        return dates.stream()
                .map(date -> new AdminUserTrendPointDto(date, usersByDate.getOrDefault(date, List.of()).size()))
                .toList();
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
}
