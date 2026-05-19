package meetings.bookmark.controller;

import meetings.bookmark.controller.models.BookmarkResponse;
import meetings.bookmark.service.BookmarkService;
import meetings.bookmark.service.models.BookmarkDto;
import meetings.common.controller.RestResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 북마크 관련 엔드포인트를 제공하는 REST API 컨트롤러 / REST API controller for bookmark-related endpoints.
 * 
 * <p>
 * 맥락: 사용자가 상품을 북마크하거나 관리할 수 있도록 HTTP API를 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 요청 수신 및 파라미터 추출</li>
 *   <li>비즈니스 로직 처리를 서비스 계층에 위임</li>
 *   <li>서비스 결과를 HTTP 응답 형식으로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client Request -> BookmarkController -> BookmarkService -> Response
 *
 * <p>
 * 부작용: 비즈니스 로직 결과에 따라 HTTP 응답 반환 (성공 시 200, 실패 시 에러 코드)
 * 
 * <p>
 * This controller provides HTTP APIs for users to save and manage product bookmarks.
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
 * This controller does not contain business logic and only handles HTTP request/response processing.
 * All business logic is processed through the {@link BookmarkService} interface.
 * The implementation class of the {@link BookmarkService} interface is automatically injected
 * through Spring's dependency injection.
 * 
 * <p>
 * The {@code @RestController} annotation indicates that this class is a REST API controller,
 * and method return values are automatically converted to JSON format and included in the HTTP response body.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "bookmark", description = "Bookmark management API")
public class BookmarkController {

        /** Service interface that handles bookmark business logic (implementation class automatically injected by Spring). */
        private final BookmarkService bookmarkService;

        /**
         * Retrieves all bookmarks for a specific user.
         * 
         * <p>
         * This method handles GET requests, receives a user ID as a parameter,
         * and returns all bookmarks saved by that user.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET /v1/bookmarks?userId=123
         * }</pre>
         * 
         * <p>
         * Success response example:
         * 
         * <pre>{@code
         * {
         *   "success": true,
         *   "data": [
         *     {
         *       "id": 1,
         *       "userId": 123,
         *       "productId": 456,
         *       "createdAt": "2024-01-01T00:00:00"
         *     }
         *   ]
         * }
         * }</pre>
         * 
         * @param userId ID of the user to retrieve (required parameter)
         * @return Response object containing success status and bookmark list
         */
        @GetMapping("/v1/bookmarks")
        @Operation(
                summary = "북마크 목록 조회 / Get bookmark list",
                description = "특정 사용자의 모든 북마크를 조회합니다. / Retrieves all bookmarks for a specific user."
        )
        @ApiResponses({
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 파라미터 / Invalid request parameters"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
        })
        public RestResponse<List<BookmarkResponse>> getBookmarks(
                        @Parameter(description = "조회할 사용자 ID / ID of the user to retrieve", required = true, example = "1") @RequestParam(value = "userId") Long userId) {
                List<BookmarkResponse> response = bookmarkService.getBookmarks(userId)
                                .stream()
                                .map(BookmarkResponse::of)
                                .toList();
                return RestResponse.success(response);
        }

        /**
         * Adds a specific product as a bookmark.
         * 
         * <p>
         * This method handles POST requests, receives a user ID and product ID,
         * and creates a new bookmark.
         * 
         * <p>
         * If the same user has already bookmarked the same product,
         * a {@link meetings.common.exception.ClientException} is thrown.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * POST /v1/products/456/bookmarks?userId=123
         * }</pre>
         * 
         * <p>
         * Success response example:
         * 
         * <pre>{@code
         * {
         *   "success": true,
         *   "data": {
         *     "id": 1,
         *     "userId": 123,
         *     "productId": 456,
         *     "createdAt": "2024-01-01T00:00:00"
         *   }
         * }
         * }</pre>
         * 
         * @param userId    ID of the user adding the bookmark (required parameter)
         * @param productId ID of the product to bookmark (path variable)
         * @return Response object containing success status and created bookmark information
         * @throws meetings.common.exception.ClientException if the same bookmark already exists
         */
        @PostMapping("/v1/products/{productId}/bookmarks")
        @Operation(
                summary = "북마크 추가 / Add bookmark",
                description = "특정 상품을 북마크로 추가합니다. 동일한 북마크가 이미 존재하면 400 오류를 반환합니다. / Adds a specific product as a bookmark. Returns 400 error if the same bookmark already exists."
        )
        @ApiResponses({
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "추가 성공 / Bookmark added successfully"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "북마크가 이미 존재하거나 잘못된 요청 / Bookmark already exists or invalid request"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
        })
        public RestResponse<BookmarkResponse> addBookmark(
                        @Parameter(description = "북마크를 추가할 사용자 ID / ID of the user adding the bookmark", required = true, example = "1") @RequestParam(value = "userId") Long userId,
                        @Parameter(description = "북마크할 상품 ID / ID of the product to bookmark", required = true, example = "456") @PathVariable(value = "productId") Long productId) {
                BookmarkDto bookmarkDto = bookmarkService.registerBookmark(userId, productId);
                BookmarkResponse response = BookmarkResponse.of(bookmarkDto);
                return RestResponse.success(response);
        }

        /**
         * Deletes a bookmark for a specific product.
         * 
         * <p>
         * This method handles DELETE requests, receives a user ID and product ID,
         * and deletes the corresponding bookmark.
         * 
         * <p>
         * If the bookmark does not exist,
         * a {@link meetings.common.exception.ClientException} is thrown.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * DELETE /v1/products/456/bookmarks?userId=123
         * }</pre>
         * 
         * <p>
         * Success response example:
         * 
         * <pre>{@code
         * {
         *   "success": true,
         *   "data": null
         * }
         * }</pre>
         * 
         * @param userId    ID of the user deleting the bookmark (required parameter)
         * @param productId ID of the product whose bookmark to delete (path variable)
         * @return Response object containing only success status (data is null)
         * @throws meetings.common.exception.ClientException if the bookmark does not exist
         */
        @DeleteMapping("/v1/products/{productId}/bookmarks")
        @Operation(
                summary = "북마크 삭제 / Delete bookmark",
                description = "특정 상품의 북마크를 삭제합니다. 북마크가 존재하지 않으면 400 오류를 반환합니다. / Deletes a bookmark for a specific product. Returns 400 error if the bookmark does not exist."
        )
        @ApiResponses({
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공 / Bookmark deleted successfully"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "북마크가 존재하지 않거나 잘못된 요청 / Bookmark does not exist or invalid request"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
        })
        public RestResponse<Void> removeBookmark(
                        @Parameter(description = "북마크를 삭제할 사용자 ID / ID of the user deleting the bookmark", required = true, example = "1") @RequestParam(value = "userId") Long userId,
                        @Parameter(description = "북마크를 삭제할 상품 ID / ID of the product whose bookmark to delete", required = true, example = "456") @PathVariable(value = "productId") Long productId) {
                bookmarkService.removeBookmark(userId, productId);
                return RestResponse.success();
        }
}
