package meetings.wallet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.controller.model.WalletResponse;
import meetings.wallet.controller.model.WalletTransactionResponse;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import meetings.wallet.service.model.WalletTransactionDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST API controller for wallet-related endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for users to view their wallet balance
 * and transaction history.
 * 
 * <p>
 * Controller responsibilities:
 * <ul>
 * <li>Receiving HTTP requests and extracting parameters</li>
 * <li>Delegating business logic processing to the service layer</li>
 * <li>Converting service results to HTTP response format</li>
 * </ul>
 * 
 * <p>
 * This controller does not contain business logic and only handles HTTP
 * request/response processing.
 * All business logic is processed through the {@link WalletService} interface.
 */
@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
@Tag(name = "wallet", description = "Wallet management API")
public class WalletController {

        private final WalletService walletService;
        private final MembershipRepository membershipRepository;

        /**
         * Retrieves the current wallet balance for the authenticated user's company.
         * 
         * <p>
         * This method handles GET requests to retrieve the authenticated user's
         * company's current wallet balance including credit balance and storage
         * capacity.
         * The company is found through the user's active membership.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET / api / v1 / wallet
         * }</pre>
         * 
         * <p>
         * Success response: 200 OK
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": {
         *     "id": 1,
         *     "companyId": 123,
         *     "creditBalance": 1000,
         *     "storageBytes": 1073741824,
         *     "storageExpiresAt": "2024-02-15T10:30:00",
         *     "createdAt": "2024-01-15T10:30:00",
         *     "updatedAt": "2024-01-20T14:45:00"
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated or user does not have active
         * membership</li>
         * </ul>
         * 
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with wallet balance information (200 OK)
         */
        @GetMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "지갑 잔액 조회 / Get wallet balance", description = "인증된 사용자의 회사 기준 현재 지갑 잔액을 조회합니다. 사용자의 활성 멤버십을 통해 회사를 찾아 지갑 정보를 조회합니다. / Retrieves the current wallet balance for the authenticated user's company. The company is found through the user's active membership. Includes credit balance and storage capacity.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership")
        })
        public ResponseEntity<RestResponse<WalletResponse>> getWallet(
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Get company ID from user's active membership
                Long companyId = membershipRepository
                                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                                                "User does not have an active membership. userId=%s".formatted(userId)))
                                .getCompany()
                                .getId();

                // Call service to get wallet
                WalletDto walletDto = walletService.getWallet(companyId);

                // Convert to response DTO
                WalletResponse response = WalletResponse.of(walletDto);

                return ResponseEntity.ok(RestResponse.success(response));
        }

        /**
         * Retrieves transaction history for the authenticated user's company's wallet.
         * 
         * <p>
         * This method handles GET requests to retrieve a paginated list of all
         * transactions for the authenticated user's company's wallet.
         * Transactions are ordered by creation date in descending order (newest first).
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET /api/v1/wallet/transactions?page=0&size=20&sort=createdAt&direction=desc
         * }</pre>
         * 
         * <p>
         * Success response: 200 OK
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": {
         *     "count": 100,
         *     "next": "http://example.com/api/v1/wallet/transactions?page=1&size=20",
         *     "previous": null,
         *     "results": [
         *       {
         *         "id": 1,
         *         "transactionType": "PURCHASE",
         *         "resourceType": "CREDIT",
         *         "amount": 1000,
         *         "orderId": 123,
         *         "description": "Purchased 1000 credits",
         *         "createdAt": "2024-01-15T10:30:00"
         *       }
         *     ]
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Query parameters:
         * <ul>
         * <li>page: Page number (0-based, default: 0, optional)</li>
         * <li>size: Page size (default: 20, max: 100, optional)</li>
         * <li>sort: Sort field - createdAt (optional)</li>
         * <li>direction: Sort direction - asc or desc (default: desc, optional)</li>
         * </ul>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated or user does not have active
         * membership</li>
         * </ul>
         * 
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @param pageable       Pageable object for pagination and sorting
         *                       (automatically bound)
         * @return Success response with paginated transaction history (200 OK)
         */
        @GetMapping("/transactions")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "거래 내역 조회 / Get transaction history", description = "인증된 사용자의 회사 기준 지갑 거래 내역을 페이지네이션으로 조회합니다. 사용자의 활성 멤버십을 통해 회사를 찾아 거래 내역을 조회합니다. 최신순으로 정렬됩니다. / Retrieves paginated transaction history for the authenticated user's company's wallet. The company is found through the user's active membership. Ordered by creation date in descending order (newest first).")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership")
        })
        public ResponseEntity<RestResponse<PageResponse<WalletTransactionResponse>>> getTransactionHistory(
                        @Parameter(description = "페이지네이션 및 정렬 파라미터 / Pagination and sorting parameters") Pageable pageable,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Get company ID from user's active membership
                Long companyId = membershipRepository
                                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                                                "User does not have an active membership. userId=%s".formatted(userId)))
                                .getCompany()
                                .getId();

                // Call service to get transaction history
                Page<WalletTransactionDto> transactionPage = walletService.getTransactionHistory(companyId, pageable);

                // Convert to response DTOs
                List<WalletTransactionResponse> results = transactionPage.getContent().stream()
                                .map(WalletTransactionResponse::of)
                                .collect(Collectors.toList());

                // Convert to Django-style pagination response
                PageResponse<WalletTransactionResponse> pageResponse = PageResponse.of(transactionPage, results);

                return ResponseEntity.ok(RestResponse.success(pageResponse));
        }
}
