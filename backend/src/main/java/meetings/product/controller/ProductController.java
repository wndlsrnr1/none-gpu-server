package meetings.product.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.global.enums.ResourceType;
import meetings.product.controller.model.ProductResponse;
import meetings.product.service.ProductService;
import meetings.product.service.model.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 상품 관련 엔드포인트를 제공하는 REST API 컨트롤러 / REST API controller for Product.
 * <p>
 * 맥락: 일반 사용자가 구매 가능한 상품(크레딧, 저장공간 등) 목록을 조회하고 상세 정보를 확인할 수 있는 기능을 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 상세 정보 조회 API 제공</li>
 *   <li>상품 목록 조회 및 필터링(검색어, 리소스 타입) API 제공</li>
 *   <li>페이지네이션 지원</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> ProductController -> ProductService -> Response
 *
 * <p>
 * 부작용: 없음 (읽기 전용 조회 서비스)
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Product", description = "Product management API (Read-only)")
public class ProductController {

        private final ProductService productService;

        @GetMapping("/{id}")
        @Operation(summary = "상품 상세 조회 / Get Product Detail", description = "상품 ID로 상품 정보를 조회합니다. / Get product information by ID.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "상품 정보 없음 / Product not found")
        })
        public RestResponse<ProductResponse> getProduct(
                        @Parameter(description = "상품 ID / Product ID") @PathVariable Long id) {
                ProductDto productDto = productService.getProduct(id);
                return RestResponse.success(ProductResponse.of(productDto));
        }

        @GetMapping
        @Operation(summary = "상품 목록 조회 / Get Product List", description = "상품 목록을 조회합니다. (검색/필터링 지원) / Get product list with search and filtering.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful")
        })
        public RestResponse<PageResponse<ProductResponse>> getProducts(
                        @Parameter(description = "검색어 (상품명) / Search keyword (name)") @RequestParam(required = false) String keyword,
                        @Parameter(description = "리소스 타입 / Resource Type") @RequestParam(required = false) ResourceType resourceType,
                        @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable) {

                Page<ProductDto> productPage = productService.searchProducts(keyword, resourceType, pageable);

                List<ProductResponse> results = productPage.getContent().stream()
                                .map(ProductResponse::of)
                                .collect(Collectors.toList());

                return RestResponse.success(PageResponse.of(productPage, results));
        }
}
