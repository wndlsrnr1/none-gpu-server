package meetings.admin.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.admin.order.controller.model.AdminOrderOverviewResponse;
import meetings.admin.order.service.AdminOrderOverviewService;
import meetings.admin.order.service.model.AdminOrderOverviewDto;
import meetings.common.controller.RestResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/order", description = "관리자 주문 관리 API")
public class AdminOrderOverviewController {

    private final AdminOrderOverviewService adminOrderOverviewService;

    @GetMapping("/overview")
    @Operation(summary = "주문 운영 요약 조회", description = "관리자 대시보드에서 사용할 주문 수, 매출 추이, 실패 주문, 최근 주문을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public RestResponse<AdminOrderOverviewResponse> getOverview() {
        AdminOrderOverviewDto overview = adminOrderOverviewService.getOverview();
        return RestResponse.success(AdminOrderOverviewResponse.of(overview));
    }
}
