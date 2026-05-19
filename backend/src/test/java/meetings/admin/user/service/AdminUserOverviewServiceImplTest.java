package meetings.admin.user.service;

import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.admin.user.service.model.AdminUserOverviewDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class AdminUserOverviewServiceImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-12T03:15:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Mock
    private UserRepository userRepository;

    @Test
    void getOverviewReturnsTodayCountsAndThirtyDayTrend() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        LocalDateTime todayStart = LocalDateTime.of(2026, 5, 12, 0, 0);

        when(userRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(todayStart, trendEnd)).thenReturn(3L);
        when(userRepository.countByIsActiveFalse()).thenReturn(2L);
        User todayUser = user(todayStart.plusHours(1));
        User previousUser = user(LocalDateTime.of(2026, 5, 10, 12, 0));
        when(userRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(todayUser, previousUser));

        AdminUserOverviewService service = new AdminUserOverviewServiceImpl(userRepository, FIXED_CLOCK);
        AdminUserOverviewDto overview = service.getOverview();

        assertThat(overview.newUserCount()).isEqualTo(3L);
        assertThat(overview.suspendedUserCount()).isEqualTo(2L);
        assertThat(overview.trends()).hasSize(30);
        assertThat(overview.trends().get(0).date()).isEqualTo(LocalDate.of(2026, 4, 13));
        assertThat(overview.trends().get(27).newUserCount()).isEqualTo(1L);
        assertThat(overview.trends().get(29).newUserCount()).isEqualTo(1L);
    }

    private User user(LocalDateTime createdAt) {
        User user = mock(User.class);
        when(user.getCreatedAt()).thenReturn(createdAt);
        return user;
    }
}
