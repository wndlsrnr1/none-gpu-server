package meetings.admin.credit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.admin.credit.controller.model.AdminCreditOverviewResponse;
import meetings.admin.credit.service.AdminCreditOverviewService;
import meetings.admin.credit.service.model.AdminCreditOverviewDto;
import meetings.common.controller.RestResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/credits")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/credit", description = "관리자 크레딧 운영 API")
public class AdminCreditOverviewController {

    private final AdminCreditOverviewService adminCreditOverviewService;

    @GetMapping("/overview")
    @Operation(summary = "크레딧 운영 요약 조회", description = "관리자 대시보드에서 사용할 크레딧 추이와 지갑 경고를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public RestResponse<AdminCreditOverviewResponse> getOverview() {
        AdminCreditOverviewDto overview = adminCreditOverviewService.getOverview();
        return RestResponse.success(AdminCreditOverviewResponse.of(overview));
    }
}
