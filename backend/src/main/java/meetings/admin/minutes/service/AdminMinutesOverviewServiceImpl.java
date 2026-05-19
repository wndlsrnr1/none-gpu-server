package meetings.admin.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.admin.minutes.service.model.AdminFailedProcessingJobItemDto;
import meetings.admin.minutes.service.model.AdminMinutesOverviewDto;
import meetings.admin.minutes.service.model.AdminProcessingTrendPointDto;
import meetings.admin.minutes.service.model.AdminVendorAlertItemDto;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.repository.VendorConfigRepository;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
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
public class AdminMinutesOverviewServiceImpl implements AdminMinutesOverviewService {

    private static final int TREND_DAYS = 30;

    private final MinutesAsyncJobRepository minutesAsyncJobRepository;
    private final VendorConfigRepository vendorConfigRepository;
    private final SessionRepository sessionRepository;
    private final Clock clock;

    @Autowired
    public AdminMinutesOverviewServiceImpl(
            MinutesAsyncJobRepository minutesAsyncJobRepository,
            VendorConfigRepository vendorConfigRepository,
            SessionRepository sessionRepository) {
        this(minutesAsyncJobRepository, vendorConfigRepository, sessionRepository, Clock.systemDefaultZone());
    }

    AdminMinutesOverviewServiceImpl(
            MinutesAsyncJobRepository minutesAsyncJobRepository,
            VendorConfigRepository vendorConfigRepository,
            SessionRepository sessionRepository,
            Clock clock) {
        this.minutesAsyncJobRepository = minutesAsyncJobRepository;
        this.vendorConfigRepository = vendorConfigRepository;
        this.sessionRepository = sessionRepository;
        this.clock = clock;
    }

    @Override
    public AdminMinutesOverviewDto getOverview() {
        LocalDate today = LocalDate.now(clock);
        List<LocalDate> dates = createTrendDates(today);
        LocalDateTime trendStart = dates.get(0).atStartOfDay();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        List<MinutesAsyncJob> trendJobs = minutesAsyncJobRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, tomorrowStart);
        List<MinutesAsyncJob> failedProcessingJobs = minutesAsyncJobRepository
                .findTop5ByStatusOrderByUpdatedAtDesc(MinutesAsyncJobStatus.FAILED);
        Map<Long, Session> sessionsById = findSessionsById(failedProcessingJobs);

        return new AdminMinutesOverviewDto(
                LocalDateTime.now(clock),
                minutesAsyncJobRepository.countByStatusAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThan(
                        MinutesAsyncJobStatus.FAILED,
                        todayStart,
                        tomorrowStart),
                vendorConfigRepository.countByIsActiveTrue(),
                vendorConfigRepository.count(),
                buildTrends(dates, trendJobs),
                failedProcessingJobs.stream()
                        .map(job -> toFailedProcessingJobItem(job, sessionsById.get(job.getSessionId())))
                        .toList(),
                vendorConfigRepository.findTop5ByIsActiveFalseOrderByUpdatedAtDesc().stream()
                        .map(this::toVendorAlertItem)
                        .toList());
    }

    private Map<Long, Session> findSessionsById(List<MinutesAsyncJob> failedProcessingJobs) {
        List<Long> sessionIds = failedProcessingJobs.stream()
                .map(MinutesAsyncJob::getSessionId)
                .distinct()
                .toList();
        if (sessionIds.isEmpty()) {
            return Map.of();
        }
        return sessionRepository.findByIdInWithCreatedByAndCompany(sessionIds).stream()
                .collect(Collectors.toMap(Session::getId, Function.identity()));
    }

    private List<AdminProcessingTrendPointDto> buildTrends(List<LocalDate> dates, List<MinutesAsyncJob> jobs) {
        Map<LocalDate, List<MinutesAsyncJob>> jobsByDate = groupByDate(
                jobs,
                job -> job.getCreatedAt().toLocalDate());
        return dates.stream()
                .map(date -> toTrendPoint(date, jobsByDate.getOrDefault(date, List.of())))
                .toList();
    }

    private AdminProcessingTrendPointDto toTrendPoint(LocalDate date, List<MinutesAsyncJob> jobs) {
        return new AdminProcessingTrendPointDto(
                date,
                countJobs(jobs, MinutesAsyncJobStatus.SUCCEEDED),
                countJobs(jobs, MinutesAsyncJobStatus.FAILED));
    }

    private AdminFailedProcessingJobItemDto toFailedProcessingJobItem(MinutesAsyncJob job, Session session) {
        User createdBy = session == null ? null : session.getCreatedBy();
        Company company = session == null ? null : session.getCompany();
        return new AdminFailedProcessingJobItemDto(
                job.getId(),
                job.getSessionId(),
                createdBy == null ? null : createdBy.getId(),
                createdBy == null ? null : createdBy.getEmail(),
                createdBy == null ? null : createdBy.getName(),
                company == null ? null : company.getId(),
                company == null ? null : company.getName(),
                job.getStatus(),
                job.getSttStatus(),
                job.getMinutesStatus(),
                job.getErrorMessage(),
                job.getUpdatedAt());
    }

    private AdminVendorAlertItemDto toVendorAlertItem(VendorConfig vendor) {
        return new AdminVendorAlertItemDto(
                vendor.getId(),
                vendor.getVendorName(),
                vendor.getConfigAlias(),
                vendor.isActive(),
                vendor.getUpdatedAt());
    }

    private long countJobs(List<MinutesAsyncJob> jobs, MinutesAsyncJobStatus status) {
        return jobs.stream()
                .filter(job -> status == job.getStatus())
                .count();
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
