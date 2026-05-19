package meetings.admin;

import meetings.admin.credit.controller.AdminCreditOverviewController;
import meetings.admin.credit.service.AdminCreditOverviewService;
import meetings.admin.credit.service.model.AdminCreditOverviewDto;
import meetings.admin.minutes.controller.AdminMinutesOverviewController;
import meetings.admin.minutes.controller.model.AdminMinutesOverviewResponse;
import meetings.admin.minutes.service.model.AdminFailedProcessingJobItemDto;
import meetings.admin.minutes.service.AdminMinutesOverviewService;
import meetings.admin.minutes.service.model.AdminMinutesOverviewDto;
import meetings.admin.order.controller.AdminOrderOverviewController;
import meetings.admin.order.service.AdminOrderOverviewService;
import meetings.admin.order.service.model.AdminOrderOverviewDto;
import meetings.admin.order.service.model.AdminOrderTodayMetricsDto;
import meetings.admin.support.controller.AdminSupportOverviewController;
import meetings.admin.support.service.AdminSupportOverviewService;
import meetings.admin.support.service.model.AdminSupportOverviewDto;
import meetings.admin.user.controller.AdminUserOverviewController;
import meetings.admin.user.service.AdminUserOverviewService;
import meetings.admin.user.service.model.AdminUserOverviewDto;
import meetings.common.controller.RestResponse;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminOverviewControllerTest {

    private static final LocalDateTime GENERATED_AT = LocalDateTime.of(2026, 5, 12, 12, 15);

    @Test
    void overviewControllersReturnRestResponsesFromDomainServices() {
        AdminOrderOverviewService orderService = mock(AdminOrderOverviewService.class);
        AdminUserOverviewService userService = mock(AdminUserOverviewService.class);
        AdminSupportOverviewService supportService = mock(AdminSupportOverviewService.class);
        AdminMinutesOverviewService minutesService = mock(AdminMinutesOverviewService.class);
        AdminCreditOverviewService creditService = mock(AdminCreditOverviewService.class);
        when(orderService.getOverview()).thenReturn(orderOverview());
        when(userService.getOverview()).thenReturn(userOverview());
        when(supportService.getOverview()).thenReturn(supportOverview());
        when(minutesService.getOverview()).thenReturn(minutesOverview());
        when(creditService.getOverview()).thenReturn(creditOverview());

        RestResponse<?> orderResponse = new AdminOrderOverviewController(orderService).getOverview();
        RestResponse<?> userResponse = new AdminUserOverviewController(userService).getOverview();
        RestResponse<?> supportResponse = new AdminSupportOverviewController(supportService).getOverview();
        RestResponse<AdminMinutesOverviewResponse> minutesResponse = new AdminMinutesOverviewController(minutesService).getOverview();
        RestResponse<?> creditResponse = new AdminCreditOverviewController(creditService).getOverview();

        assertThat(orderResponse.getErrorCode()).isNull();
        assertThat(userResponse.getErrorCode()).isNull();
        assertThat(supportResponse.getErrorCode()).isNull();
        assertThat(minutesResponse.getErrorCode()).isNull();
        assertThat(creditResponse.getErrorCode()).isNull();
        assertThat(orderResponse.getBody()).isNotNull();
        assertThat(userResponse.getBody()).isNotNull();
        assertThat(supportResponse.getBody()).isNotNull();
        assertThat(minutesResponse.getBody()).isNotNull();
        assertThat(creditResponse.getBody()).isNotNull();
        assertThat(minutesResponse.getBody().failedProcessingJobs().get(0).userEmail())
                .isEqualTo("failed-user@example.com");
        assertThat(minutesResponse.getBody().failedProcessingJobs().get(0).username())
                .isEqualTo("실패 사용자");
        assertThat(minutesResponse.getBody().failedProcessingJobs().get(0).companyName())
                .isEqualTo("실패 회사");
    }

    private AdminOrderOverviewDto orderOverview() {
        return new AdminOrderOverviewDto(
                GENERATED_AT,
                new AdminOrderTodayMetricsDto(1L, new BigDecimal("1000")),
                List.of(),
                List.of(),
                List.of());
    }

    private AdminUserOverviewDto userOverview() {
        return new AdminUserOverviewDto(GENERATED_AT, 1L, 0L, List.of());
    }

    private AdminSupportOverviewDto supportOverview() {
        return new AdminSupportOverviewDto(GENERATED_AT, 1L, List.of(), List.of(), List.of());
    }

    private AdminMinutesOverviewDto minutesOverview() {
        return new AdminMinutesOverviewDto(
                GENERATED_AT,
                1L,
                1L,
                2L,
                List.of(),
                List.of(new AdminFailedProcessingJobItemDto(
                        301L,
                        77L,
                        11L,
                        "failed-user@example.com",
                        "실패 사용자",
                        21L,
                        "실패 회사",
                        MinutesAsyncJobStatus.FAILED,
                        MinutesAsyncJobStatus.SUCCEEDED,
                        MinutesAsyncJobStatus.FAILED,
                        "minutes failed",
                        GENERATED_AT)),
                List.of());
    }

    private AdminCreditOverviewDto creditOverview() {
        return new AdminCreditOverviewDto(GENERATED_AT, 1L, 2L, List.of(), List.of());
    }
}
