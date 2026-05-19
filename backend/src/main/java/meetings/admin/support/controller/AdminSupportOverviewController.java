package meetings.admin.support.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.admin.support.controller.model.AdminSupportOverviewResponse;
import meetings.admin.support.service.AdminSupportOverviewService;
import meetings.admin.support.service.model.AdminSupportOverviewDto;
import meetings.common.controller.RestResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/support-inquiries")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/support", description = "관리자 1:1 문의 운영 API")
public class AdminSupportOverviewController {

    private final AdminSupportOverviewService adminSupportOverviewService;

    @GetMapping("/overview")
    @Operation(summary = "문의 운영 요약 조회", description = "관리자 대시보드에서 사용할 대기 문의, 문의 추이, 최근 문의를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public RestResponse<AdminSupportOverviewResponse> getOverview() {
        AdminSupportOverviewDto overview = adminSupportOverviewService.getOverview();
        return RestResponse.success(AdminSupportOverviewResponse.of(overview));
    }
}
