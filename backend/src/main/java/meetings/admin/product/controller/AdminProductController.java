package meetings.admin.product.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.admin.product.controller.model.AdminProductCreateRequest;
import meetings.admin.product.controller.model.AdminProductResponse;
import meetings.admin.product.controller.model.AdminProductUpdateRequest;
import meetings.admin.product.service.AdminProductService;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 상품 관리 컨트롤러
 *
 * <p>
 * 맥락: 관리자 페이지(백오피스)에서 시스템의 유료 상품(크레딧, 저장공간 패키지 등)을 관리하기 위해 호출됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품의 생성, 수정, 삭제 및 상세 정보 조회 기능 제공</li>
 *   <li>전체 상품 목록 조회 및 필터링(상품명, 리소스 타입 등) 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 관리자 요청(HTTP) -> Controller -> AdminProductService -> DB 반영 및 결과 반환
 *
 * <p>
 * 부작용: 상품 정보 변경 시 사용자에게 노출되는 상품 목록 및 가격이 즉시 업데이트됨
 */
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@Tag(name = "Admin Product", description = "Admin Product management API")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final AdminProductService adminProductService;

    @PostMapping
    @Operation(summary = "상품 생성 (관리자) / Create Product (Admin)", description = "새로운 상품을 생성합니다. / Create a new product.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "생성 성공 / Creation successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request")
    })
    public ResponseEntity<RestResponse<AdminProductResponse>> createProduct(
            @RequestBody @Valid AdminProductCreateRequest request) {
        ProductDto productDto = adminProductService.createProduct(request.toDto());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(AdminProductResponse.of(productDto)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "상품 수정 (관리자) / Update Product (Admin)", description = "기존 상품 정보를 수정합니다. / Update an existing product.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정 성공 / Update successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "상품 정보 없음 / Product not found")
    })
    public RestResponse<AdminProductResponse> updateProduct(
            @Parameter(description = "상품 ID / Product ID") @PathVariable Long id,
            @RequestBody @Valid AdminProductUpdateRequest request) {
        ProductDto productDto = adminProductService.updateProduct(id, request.toDto());
        return RestResponse.success(AdminProductResponse.of(productDto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "상품 삭제 (관리자) / Delete Product (Admin)", description = "상품을 삭제합니다. / Delete a product.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공 / Deletion successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "상품 정보 없음 / Product not found")
    })
    public RestResponse<Void> deleteProduct(
            @Parameter(description = "상품 ID / Product ID") @PathVariable Long id) {
        adminProductService.deleteProduct(id);
        return RestResponse.success();
    }

    @GetMapping("/{id}")
    @Operation(summary = "상품 상세 조회 (관리자) / Get Product Detail (Admin)", description = "상품 ID로 상품 정보를 조회합니다. / Get product information by ID.")
    public RestResponse<AdminProductResponse> getProduct(
            @Parameter(description = "상품 ID / Product ID") @PathVariable Long id) {
        ProductDto productDto = adminProductService.getProduct(id);
        return RestResponse.success(AdminProductResponse.of(productDto));
    }

    @GetMapping
    @Operation(summary = "상품 목록 조회 (관리자) / List Products (Admin)", description = "상품 목록을 조회합니다. / List products with filtering.")
    public RestResponse<PageResponse<AdminProductResponse>> listProducts(
            @Parameter(description = "검색어 (상품명) / Search keyword (name)") @RequestParam(required = false) String keyword,
            @Parameter(description = "리소스 타입 / Resource Type") @RequestParam(required = false) ResourceType resourceType,
            @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable) {
        
        Page<ProductDto> productPage = adminProductService.listProducts(keyword, resourceType, pageable);
        
        List<AdminProductResponse> results = productPage.getContent().stream()
                .map(AdminProductResponse::of)
                .collect(Collectors.toList());
        
        return RestResponse.success(PageResponse.of(productPage, results));
    }
}
