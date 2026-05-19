package meetings.dashboard.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.controller.RestResponse;
import meetings.dashboard.controller.model.MyPageStatsResponse;
import meetings.dashboard.service.DashboardService;
import meetings.dashboard.service.model.MyPageStatsDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 대시보드(자기 자신 페이지) 통계 API REST 컨트롤러 / REST API controller for dashboard (my-page) statistics.
 *
 * <p>
 * 맥락: 인증된 사용자의 회사 기준 통계(총 이용시간, 회의 횟수, 활성 부서, 오디오 저장 용량, 저장된 문서 수)를
 * 조회하는 엔드포인트를 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>사용자 인증 및 멤버십 기반 권한 확인</li>
 *   <li>도메인 간 통계 데이터 취합 서비스 호출</li>
 *   <li>통계 데이터를 응답 DTO로 변환 및 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client Request -> DashboardController -> MembershipQueryService (ID 조회) -> DashboardService -> Response
 *
 * <p>
 * 부작용: 통계 데이터 조회 수행 (상태 변경 없음)
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "dashboard", description = "Dashboard / My-page statistics API")
public class DashboardController {

        private final DashboardService dashboardService;
        private final MembershipQueryService membershipQueryService;

        /**
         * 인증된 사용자의 회사에 대한 자기 자신 페이지 통계를 조회합니다.
         *
         * <p>MembershipQueryService로 companyId를 얻은 뒤, DashboardService에서 5가지 지표를 모아
         * MyPageStatsResponse로 반환합니다.
         *
         * @param authentication 인증 객체 (JWT 기반, user_id 및 활성 멤버십 필요)
         * @return 200 OK, body에 MyPageStatsResponse (totalUsedMinutes, totalMeetingCount,
         *         activeDepartmentCount, totalAudioStorageBytes, storedDocumentCount)
         */
        @GetMapping("/my-stats")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "자기 자신 페이지 통계 조회 / Get my-page statistics", description = "인증된 사용자의 회사 기준 통계(총 이용시간, 회의 횟수, 활성 부서, 오디오 저장 용량, 저장된 문서)를 조회합니다. / Retrieves statistics for the authenticated user's company: total used minutes, meeting count, active departments, audio storage, stored documents.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership")
        })
        public ResponseEntity<RestResponse<MyPageStatsResponse>> getMyPageStats(Authentication authentication) {
                Long companyId = membershipQueryService.getCompanyIdFromAuthentication(authentication);
                MyPageStatsDto dto = dashboardService.getMyPageStats(companyId);
                MyPageStatsResponse response = MyPageStatsResponse.of(dto);
                return ResponseEntity.ok(RestResponse.success(response));
        }
}
