package meetings.admin.support.service;

import meetings.admin.support.service.model.AdminPendingInquiryItemDto;
import meetings.admin.support.service.model.AdminRecentInquiryItemDto;
import meetings.admin.support.service.model.AdminSupportInquiryTrendPointDto;
import meetings.admin.support.service.model.AdminSupportOverviewDto;
import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.repository.SupportInquiryRepository;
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
public class AdminSupportOverviewServiceImpl implements AdminSupportOverviewService {

    private static final int TREND_DAYS = 30;

    private final SupportInquiryRepository supportInquiryRepository;
    private final Clock clock;

    @Autowired
    public AdminSupportOverviewServiceImpl(SupportInquiryRepository supportInquiryRepository) {
        this(supportInquiryRepository, Clock.systemDefaultZone());
    }

    AdminSupportOverviewServiceImpl(SupportInquiryRepository supportInquiryRepository, Clock clock) {
        this.supportInquiryRepository = supportInquiryRepository;
        this.clock = clock;
    }

    @Override
    public AdminSupportOverviewDto getOverview() {
        LocalDate today = LocalDate.now(clock);
        List<LocalDate> dates = createTrendDates(today);
        LocalDateTime trendStart = dates.get(0).atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        List<SupportInquiry> createdInquiries = supportInquiryRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, tomorrowStart);
        List<SupportInquiry> answeredInquiries = supportInquiryRepository
                .findByAnsweredAtGreaterThanEqualAndAnsweredAtLessThan(trendStart, tomorrowStart);

        return new AdminSupportOverviewDto(
                LocalDateTime.now(clock),
                supportInquiryRepository.countByStatus(SupportInquiryStatus.PENDING),
                buildTrends(dates, createdInquiries, answeredInquiries),
                supportInquiryRepository.findTop5ByStatusOrderByCreatedAtAsc(SupportInquiryStatus.PENDING).stream()
                        .map(this::toPendingInquiryItem)
                        .toList(),
                supportInquiryRepository.findTop5ByOrderByCreatedAtDesc().stream()
                        .map(this::toRecentInquiryItem)
                        .toList());
    }

    private List<AdminSupportInquiryTrendPointDto> buildTrends(
            List<LocalDate> dates,
            List<SupportInquiry> createdInquiries,
            List<SupportInquiry> answeredInquiries) {
        Map<LocalDate, List<SupportInquiry>> createdByDate = groupByDate(
                createdInquiries,
                inquiry -> inquiry.getCreatedAt().toLocalDate());
        Map<LocalDate, List<SupportInquiry>> answeredByDate = groupByDate(
                answeredInquiries,
                inquiry -> inquiry.getAnsweredAt().toLocalDate());

        return dates.stream()
                .map(date -> new AdminSupportInquiryTrendPointDto(
                        date,
                        createdByDate.getOrDefault(date, List.of()).size(),
                        answeredByDate.getOrDefault(date, List.of()).size()))
                .toList();
    }

    private AdminPendingInquiryItemDto toPendingInquiryItem(SupportInquiry inquiry) {
        return new AdminPendingInquiryItemDto(
                inquiry.getId(),
                inquiry.getTitle(),
                inquiry.getUser().getEmail(),
                inquiry.getCreatedAt());
    }

    private AdminRecentInquiryItemDto toRecentInquiryItem(SupportInquiry inquiry) {
        return new AdminRecentInquiryItemDto(
                inquiry.getId(),
                inquiry.getTitle(),
                inquiry.getUser().getEmail(),
                inquiry.getStatus(),
                inquiry.getCreatedAt());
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
