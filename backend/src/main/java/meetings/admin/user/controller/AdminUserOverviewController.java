package meetings.admin.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.admin.user.controller.model.AdminUserOverviewResponse;
import meetings.admin.user.service.AdminUserOverviewService;
import meetings.admin.user.service.model.AdminUserOverviewDto;
import meetings.common.controller.RestResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/user", description = "관리자 사용자 관리 API")
public class AdminUserOverviewController {

    private final AdminUserOverviewService adminUserOverviewService;

    @GetMapping("/overview")
    @Operation(summary = "사용자 운영 요약 조회", description = "관리자 대시보드에서 사용할 신규 사용자, 정지 계정, 사용자 증가 추이를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public RestResponse<AdminUserOverviewResponse> getOverview() {
        AdminUserOverviewDto overview = adminUserOverviewService.getOverview();
        return RestResponse.success(AdminUserOverviewResponse.of(overview));
    }
}
