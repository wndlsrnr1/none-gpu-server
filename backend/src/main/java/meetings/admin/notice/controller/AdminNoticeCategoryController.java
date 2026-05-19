package meetings.admin.notice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.admin.notice.controller.model.AdminNoticeCategoryCreateRequest;
import meetings.admin.notice.controller.model.AdminNoticeCategoryDisplayOrderRequest;
import meetings.admin.notice.controller.model.AdminNoticeCategoryResponse;
import meetings.admin.notice.controller.model.AdminNoticeCategoryUpdateRequest;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.notice.service.NoticeCategoryService;
import meetings.notice.service.model.NoticeCategoryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Admin notice category management API controller.
 */
@RestController
@RequestMapping("/api/v1/admin/notice-categories")
@RequiredArgsConstructor
@Tag(name = "admin/notice-categories", description = "Admin notice category management API")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNoticeCategoryController {

    private final NoticeCategoryService noticeCategoryService;

    @PostMapping
    @Operation(summary = "공지 카테고리 생성 (관리자) / Create notice category (admin)")
    public ResponseEntity<RestResponse<AdminNoticeCategoryResponse>> createCategory(
            @Valid @RequestBody AdminNoticeCategoryCreateRequest request) {
        NoticeCategoryDto category = noticeCategoryService.create(request.toDto());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(AdminNoticeCategoryResponse.of(category)));
    }

    @GetMapping
    @Operation(summary = "공지 카테고리 목록 조회 (관리자) / List notice categories (admin)")
    public RestResponse<PageResponse<AdminNoticeCategoryResponse>> listCategories(
            @Parameter(description = "검색어 / Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 / Active state") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable) {
        Page<NoticeCategoryDto> categoryPage = noticeCategoryService.list(keyword, isActive, pageable);
        List<AdminNoticeCategoryResponse> results = categoryPage.getContent().stream()
                .map(AdminNoticeCategoryResponse::of)
                .collect(Collectors.toList());

        return RestResponse.success(PageResponse.of(categoryPage, results));
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "공지 카테고리 상세 조회 (관리자) / Get notice category detail (admin)")
    public RestResponse<AdminNoticeCategoryResponse> getCategory(
            @Parameter(description = "공지 카테고리 ID / Notice category ID") @PathVariable Long categoryId) {
        return RestResponse.success(AdminNoticeCategoryResponse.of(noticeCategoryService.get(categoryId)));
    }

    @PutMapping("/{categoryId}")
    @Operation(summary = "공지 카테고리 수정 (관리자) / Update notice category (admin)")
    public RestResponse<AdminNoticeCategoryResponse> updateCategory(
            @Parameter(description = "공지 카테고리 ID / Notice category ID") @PathVariable Long categoryId,
            @Valid @RequestBody AdminNoticeCategoryUpdateRequest request) {
        NoticeCategoryDto category = noticeCategoryService.update(categoryId, request.toDto());
        return RestResponse.success(AdminNoticeCategoryResponse.of(category));
    }

    @PutMapping("/display-order")
    @Operation(summary = "공지 카테고리 표시 순서 변경 (관리자) / Update notice category display order (admin)")
    public RestResponse<List<AdminNoticeCategoryResponse>> updateDisplayOrder(
            @Valid @RequestBody AdminNoticeCategoryDisplayOrderRequest request) {
        List<AdminNoticeCategoryResponse> results = noticeCategoryService.reorder(request.getCategoryIds()).stream()
                .map(AdminNoticeCategoryResponse::of)
                .collect(Collectors.toList());
        return RestResponse.success(results);
    }

    @DeleteMapping("/{categoryId}")
    @Operation(summary = "공지 카테고리 삭제 (관리자) / Delete notice category (admin)")
    public ResponseEntity<RestResponse<Void>> deleteCategory(
            @Parameter(description = "공지 카테고리 ID / Notice category ID") @PathVariable Long categoryId) {
        noticeCategoryService.delete(categoryId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(RestResponse.success());
    }
}
