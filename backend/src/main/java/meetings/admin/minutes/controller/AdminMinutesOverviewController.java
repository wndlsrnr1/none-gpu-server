package meetings.admin.minutes.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.admin.minutes.controller.model.AdminMinutesOverviewResponse;
import meetings.admin.minutes.service.AdminMinutesOverviewService;
import meetings.admin.minutes.service.model.AdminMinutesOverviewDto;
import meetings.common.controller.RestResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/minutes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/minutes", description = "관리자 회의록 처리 운영 API")
public class AdminMinutesOverviewController {

    private final AdminMinutesOverviewService adminMinutesOverviewService;

    @GetMapping("/overview")
    @Operation(summary = "회의록 처리 운영 요약 조회", description = "관리자 대시보드에서 사용할 처리 실패, 처리 추이, 벤더 상태를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public RestResponse<AdminMinutesOverviewResponse> getOverview() {
        AdminMinutesOverviewDto overview = adminMinutesOverviewService.getOverview();
        return RestResponse.success(AdminMinutesOverviewResponse.of(overview));
    }
}
