package meetings.admin.credit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.admin.credit.controller.model.AdminCreditAccountResponse;
import meetings.admin.credit.controller.model.AdminCreditAdjustmentRequest;
import meetings.admin.credit.controller.model.AdminCreditLogResponse;
import meetings.admin.credit.controller.model.AdminStorageAdjustmentRequest;
import meetings.admin.credit.service.AdminCreditService;
import meetings.admin.credit.service.model.AdminCreditAccountDto;
import meetings.admin.credit.service.model.AdminCreditLogDto;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for administrator credit management.
 */
@RestController
@RequestMapping("/api/v1/admin/credits")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin/credit", description = "관리자 크레딧 관리 API")
public class AdminCreditController {

    private final AdminCreditService adminCreditService;

    /**
     * Lists user credit accounts for administrator management.
     *
     * @param keyword  Email or username search keyword
     * @param pageable Pagination information
     * @return Paginated administrator credit accounts
     */
    @GetMapping("/users")
    @Operation(summary = "사용자별 크레딧 현황 조회", description = "관리자가 사용자별 회사 크레딧과 저장 용량 현황을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음")
    })
    public ResponseEntity<RestResponse<PageResponse<AdminCreditAccountResponse>>> listCreditAccounts(
            @Parameter(description = "검색 키워드", example = "user@example.com") @RequestParam(required = false) String keyword,
            @Parameter(description = "페이지네이션 정보") Pageable pageable) {
        Page<AdminCreditAccountDto> accountPage = adminCreditService.listCreditAccounts(keyword, pageable);
        List<AdminCreditAccountResponse> results = accountPage.getContent().stream()
                .map(AdminCreditAccountResponse::of)
                .toList();

        return ResponseEntity.ok(RestResponse.success(PageResponse.of(accountPage, results)));
    }

    /**
     * Retrieves the selected user's company credit account.
     *
     * @param userId Selected user ID
     * @return Administrator credit account response
     */
    @GetMapping("/users/{userId}")
    @Operation(summary = "사용자 회사 크레딧 상세 조회", description = "관리자가 선택한 사용자의 활성 멤버십 회사를 기준으로 현재 크레딧과 저장 용량을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음"),
            @ApiResponse(responseCode = "404", description = "사용자 없음")
    })
    public ResponseEntity<RestResponse<AdminCreditAccountResponse>> getCreditAccount(
            @Parameter(description = "사용자 ID", required = true, example = "21") @PathVariable Long userId) {
        AdminCreditAccountDto account = adminCreditService.getCreditAccount(userId);
        return ResponseEntity.ok(RestResponse.success(AdminCreditAccountResponse.of(account)));
    }

    /**
     * Retrieves credit and storage logs for the selected user's company wallet.
     *
     * @param userId   Selected user ID
     * @param pageable Pagination information
     * @return Paginated administrator credit logs
     */
    @GetMapping("/users/{userId}/logs")
    @Operation(summary = "사용자별 크레딧 로그 조회", description = "관리자가 선택한 사용자의 활성 멤버십 회사 기준 크레딧과 저장 용량 거래 로그를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음"),
            @ApiResponse(responseCode = "404", description = "사용자 없음")
    })
    public ResponseEntity<RestResponse<PageResponse<AdminCreditLogResponse>>> getCreditLogs(
            @Parameter(description = "사용자 ID", required = true, example = "21") @PathVariable Long userId,
            @Parameter(description = "페이지네이션 정보") Pageable pageable) {
        Page<AdminCreditLogDto> logPage = adminCreditService.getCreditLogs(userId, pageable);
        List<AdminCreditLogResponse> results = logPage.getContent().stream()
                .map(AdminCreditLogResponse::of)
                .toList();

        return ResponseEntity.ok(RestResponse.success(PageResponse.of(logPage, results)));
    }

    /**
     * Adjusts company credit for the selected user.
     *
     * @param userId  Selected user ID
     * @param request Credit adjustment request
     * @return Success response
     */
    @PostMapping("/users/{userId}/credit-adjustments")
    @Operation(summary = "회사 크레딧 조정", description = "관리자가 선택한 사용자의 활성 멤버십 회사 크레딧을 조정합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조정 성공"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 잔액 부족"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음"),
            @ApiResponse(responseCode = "404", description = "사용자 없음")
    })
    public ResponseEntity<RestResponse<Void>> adjustCredit(
            @Parameter(description = "사용자 ID", required = true, example = "21") @PathVariable Long userId,
            @Valid @RequestBody AdminCreditAdjustmentRequest request) {
        adminCreditService.adjustCredit(userId, request.getAmount(), request.getDescription());
        return ResponseEntity.ok(RestResponse.success());
    }

    /**
     * Adjusts company storage for the selected user.
     *
     * @param userId  Selected user ID
     * @param request Storage adjustment request
     * @return Success response
     */
    @PostMapping("/users/{userId}/storage-adjustments")
    @Operation(summary = "회사 저장 용량 조정", description = "관리자가 선택한 사용자의 활성 멤버십 회사 저장 용량을 조정합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조정 성공"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 용량 부족"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "403", description = "관리자 권한 없음"),
            @ApiResponse(responseCode = "404", description = "사용자 없음")
    })
    public ResponseEntity<RestResponse<Void>> adjustStorage(
            @Parameter(description = "사용자 ID", required = true, example = "21") @PathVariable Long userId,
            @Valid @RequestBody AdminStorageAdjustmentRequest request) {
        adminCreditService.adjustStorage(userId, request.getAmountBytes(), request.getExpiresAt(), request.getDescription());
        return ResponseEntity.ok(RestResponse.success());
    }
}
