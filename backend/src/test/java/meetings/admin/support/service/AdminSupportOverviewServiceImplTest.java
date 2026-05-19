package meetings.admin.support.service;

import meetings.admin.support.service.model.AdminSupportOverviewDto;
import meetings.admin.support.service.model.AdminPendingInquiryItemDto;
import meetings.admin.support.service.model.AdminRecentInquiryItemDto;
import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.repository.SupportInquiryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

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
class AdminSupportOverviewServiceImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-12T03:15:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Mock
    private SupportInquiryRepository supportInquiryRepository;

    @Test
    void getOverviewReturnsPendingCountsTrendsQueuesAndRecentInquiries() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        SupportInquiry pending = inquiry(10L, "결제 문의", "pending@example.com", SupportInquiryStatus.PENDING,
                LocalDateTime.of(2026, 5, 12, 9, 0), null);
        SupportInquiry answered = inquiry(11L, "사용 문의", "answered@example.com", SupportInquiryStatus.ANSWERED,
                LocalDateTime.of(2026, 5, 10, 9, 0), LocalDateTime.of(2026, 5, 12, 10, 0));

        when(supportInquiryRepository.countByStatus(SupportInquiryStatus.PENDING)).thenReturn(4L);
        when(supportInquiryRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(pending, answered));
        when(supportInquiryRepository.findByAnsweredAtGreaterThanEqualAndAnsweredAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(answered));
        when(supportInquiryRepository.findTop5ByStatusOrderByCreatedAtAsc(SupportInquiryStatus.PENDING))
                .thenReturn(List.of(pending));
        when(supportInquiryRepository.findTop5ByOrderByCreatedAtDesc()).thenReturn(List.of(pending, answered));

        AdminSupportOverviewService service = new AdminSupportOverviewServiceImpl(supportInquiryRepository, FIXED_CLOCK);
        AdminSupportOverviewDto overview = service.getOverview();

        assertThat(overview.pendingInquiryCount()).isEqualTo(4L);
        assertThat(overview.trends()).hasSize(30);
        assertThat(overview.trends().get(0).date()).isEqualTo(LocalDate.of(2026, 4, 13));
        assertThat(overview.trends().get(29).createdCount()).isEqualTo(1L);
        assertThat(overview.trends().get(29).answeredCount()).isEqualTo(1L);
        assertThat(overview.pendingInquiries()).extracting(AdminPendingInquiryItemDto::title)
                .containsExactly("결제 문의");
        assertThat(overview.recentInquiries()).extracting(AdminRecentInquiryItemDto::userEmail)
                .containsExactly("pending@example.com", "answered@example.com");
    }

    private SupportInquiry inquiry(
            Long id,
            String title,
            String email,
            SupportInquiryStatus status,
            LocalDateTime createdAt,
            LocalDateTime answeredAt) {
        SupportInquiry inquiry = mock(SupportInquiry.class);
        meetings.accounts.entity.User user = mock(meetings.accounts.entity.User.class);
        when(user.getEmail()).thenReturn(email);
        when(inquiry.getId()).thenReturn(id);
        when(inquiry.getTitle()).thenReturn(title);
        when(inquiry.getUser()).thenReturn(user);
        when(inquiry.getStatus()).thenReturn(status);
        when(inquiry.getCreatedAt()).thenReturn(createdAt);
        when(inquiry.getAnsweredAt()).thenReturn(answeredAt);
        return inquiry;
    }
}
