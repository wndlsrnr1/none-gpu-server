package meetings.admin.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.admin.minutes.service.model.AdminMinutesOverviewDto;
import meetings.admin.minutes.service.model.AdminFailedProcessingJobItemDto;
import meetings.admin.minutes.service.model.AdminVendorAlertItemDto;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.repository.VendorConfigRepository;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminMinutesOverviewServiceImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-12T03:15:00Z"),
            ZoneId.of("Asia/Seoul"));

    @Mock
    private MinutesAsyncJobRepository minutesAsyncJobRepository;

    @Mock
    private VendorConfigRepository vendorConfigRepository;

    @Mock
    private SessionRepository sessionRepository;

    @Test
    void getOverviewReturnsProcessingTrendFailedJobsAndVendorAlertsWithoutSecrets() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        LocalDateTime todayStart = LocalDateTime.of(2026, 5, 12, 0, 0);
        MinutesAsyncJob succeeded = job(1L, 50L, MinutesAsyncJobStatus.SUCCEEDED, null, todayStart.plusHours(1));
        MinutesAsyncJob failed = job(2L, 51L, MinutesAsyncJobStatus.FAILED, "minutes failed", todayStart.plusHours(2));
        Session failedSession = session(51L, user(11L, "failed-user@example.com", "실패 사용자"), company(21L, "실패 회사"));
        VendorConfig inactiveVendor = vendor(7L, "Google Vertex", "primary-vertex", false, todayStart.plusHours(3));

        when(minutesAsyncJobRepository.countByStatusAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThan(
                MinutesAsyncJobStatus.FAILED, todayStart, trendEnd)).thenReturn(2L);
        when(minutesAsyncJobRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(succeeded, failed));
        when(minutesAsyncJobRepository.findTop5ByStatusOrderByUpdatedAtDesc(MinutesAsyncJobStatus.FAILED))
                .thenReturn(List.of(failed));
        when(sessionRepository.findByIdInWithCreatedByAndCompany(List.of(51L))).thenReturn(List.of(failedSession));
        when(vendorConfigRepository.countByIsActiveTrue()).thenReturn(1L);
        when(vendorConfigRepository.count()).thenReturn(3L);
        when(vendorConfigRepository.findTop5ByIsActiveFalseOrderByUpdatedAtDesc()).thenReturn(List.of(inactiveVendor));

        AdminMinutesOverviewService service = new AdminMinutesOverviewServiceImpl(
                minutesAsyncJobRepository,
                vendorConfigRepository,
                sessionRepository,
                FIXED_CLOCK);
        AdminMinutesOverviewDto overview = service.getOverview();

        assertThat(overview.failedProcessingCount()).isEqualTo(2L);
        assertThat(overview.activeVendorCount()).isEqualTo(1L);
        assertThat(overview.totalVendorCount()).isEqualTo(3L);
        assertThat(overview.trends()).hasSize(30);
        assertThat(overview.trends().get(0).date()).isEqualTo(LocalDate.of(2026, 4, 13));
        assertThat(overview.trends().get(29).succeededCount()).isEqualTo(1L);
        assertThat(overview.trends().get(29).failedCount()).isEqualTo(1L);
        assertThat(overview.failedProcessingJobs()).extracting(AdminFailedProcessingJobItemDto::errorMessage)
                .containsExactly("minutes failed");
        assertThat(overview.failedProcessingJobs()).extracting(AdminFailedProcessingJobItemDto::userEmail)
                .containsExactly("failed-user@example.com");
        assertThat(overview.failedProcessingJobs()).extracting(AdminFailedProcessingJobItemDto::username)
                .containsExactly("실패 사용자");
        assertThat(overview.failedProcessingJobs()).extracting(AdminFailedProcessingJobItemDto::companyName)
                .containsExactly("실패 회사");
        verify(sessionRepository).findByIdInWithCreatedByAndCompany(List.of(51L));
        assertThat(overview.vendorAlerts()).extracting(AdminVendorAlertItemDto::configAlias)
                .containsExactly("primary-vertex");
    }

    @Test
    void getOverviewKeepsFailedJobWhenSessionContextIsMissing() {
        LocalDateTime trendStart = LocalDateTime.of(2026, 4, 13, 0, 0);
        LocalDateTime trendEnd = LocalDateTime.of(2026, 5, 13, 0, 0);
        LocalDateTime todayStart = LocalDateTime.of(2026, 5, 12, 0, 0);
        MinutesAsyncJob failed = job(3L, 52L, MinutesAsyncJobStatus.FAILED, "session missing", todayStart.plusHours(4));

        when(minutesAsyncJobRepository.countByStatusAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThan(
                MinutesAsyncJobStatus.FAILED, todayStart, trendEnd)).thenReturn(1L);
        when(minutesAsyncJobRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(trendStart, trendEnd))
                .thenReturn(List.of(failed));
        when(minutesAsyncJobRepository.findTop5ByStatusOrderByUpdatedAtDesc(MinutesAsyncJobStatus.FAILED))
                .thenReturn(List.of(failed));
        when(sessionRepository.findByIdInWithCreatedByAndCompany(List.of(52L))).thenReturn(List.of());
        when(vendorConfigRepository.countByIsActiveTrue()).thenReturn(1L);
        when(vendorConfigRepository.count()).thenReturn(1L);
        when(vendorConfigRepository.findTop5ByIsActiveFalseOrderByUpdatedAtDesc()).thenReturn(List.of());

        AdminMinutesOverviewService service = new AdminMinutesOverviewServiceImpl(
                minutesAsyncJobRepository,
                vendorConfigRepository,
                sessionRepository,
                FIXED_CLOCK);
        AdminMinutesOverviewDto overview = service.getOverview();

        assertThat(overview.failedProcessingJobs()).hasSize(1);
        AdminFailedProcessingJobItemDto failedJob = overview.failedProcessingJobs().get(0);
        assertThat(failedJob.userId()).isNull();
        assertThat(failedJob.userEmail()).isNull();
        assertThat(failedJob.username()).isNull();
        assertThat(failedJob.companyId()).isNull();
        assertThat(failedJob.companyName()).isNull();
    }

    private MinutesAsyncJob job(
            Long id,
            Long sessionId,
            MinutesAsyncJobStatus status,
            String errorMessage,
            LocalDateTime createdAt) {
        MinutesAsyncJob job = mock(MinutesAsyncJob.class);
        when(job.getId()).thenReturn(id);
        when(job.getSessionId()).thenReturn(sessionId);
        when(job.getStatus()).thenReturn(status);
        when(job.getSttStatus()).thenReturn(status);
        when(job.getMinutesStatus()).thenReturn(status);
        when(job.getErrorMessage()).thenReturn(errorMessage);
        when(job.getCreatedAt()).thenReturn(createdAt);
        when(job.getUpdatedAt()).thenReturn(createdAt);
        return job;
    }

    private Session session(Long id, User createdBy, Company company) {
        Session session = Session.builder()
                .createdBy(createdBy)
                .company(company)
                .build();
        session.setId(id);
        return session;
    }

    private User user(Long id, String email, String username) {
        User user = User.builder()
                .email(email)
                .username(username)
                .password("password")
                .build();
        user.setId(id);
        return user;
    }

    private Company company(Long id, String name) {
        Company company = Company.builder()
                .name(name)
                .build();
        company.setId(id);
        return company;
    }

    private VendorConfig vendor(Long id, String vendorName, String configAlias, boolean active, LocalDateTime updatedAt) {
        VendorConfig vendorConfig = mock(VendorConfig.class);
        when(vendorConfig.getId()).thenReturn(id);
        when(vendorConfig.getVendorName()).thenReturn(vendorName);
        when(vendorConfig.getConfigAlias()).thenReturn(configAlias);
        when(vendorConfig.isActive()).thenReturn(active);
        when(vendorConfig.getUpdatedAt()).thenReturn(updatedAt);
        return vendorConfig;
    }
}
