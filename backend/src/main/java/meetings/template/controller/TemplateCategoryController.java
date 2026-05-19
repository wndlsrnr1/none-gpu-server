package meetings.template.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.template.controller.model.TemplateCategoryCreateRequest;
import meetings.template.controller.model.TemplateCategoryResponse;
import meetings.template.controller.model.TemplateCategoryUpdateRequest;
import meetings.template.service.TemplateCategoryService;
import meetings.template.service.model.TemplateCategoryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/template-categories")
@RequiredArgsConstructor
@Tag(name = "template-category", description = "템플릿 카테고리 관리 API")
public class TemplateCategoryController {

    private final TemplateCategoryService templateCategoryService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "템플릿 카테고리 생성", description = "인증된 사용자의 회사에 템플릿 카테고리를 생성합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "생성 성공"),
            @ApiResponse(responseCode = "400", description = "검증 오류"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "409", description = "회사 내 카테고리명 중복")
    })
    public ResponseEntity<RestResponse<TemplateCategoryResponse>> createCategory(
            @Valid @RequestBody TemplateCategoryCreateRequest request,
            Authentication authentication) {

        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        TemplateCategoryDto categoryDto = templateCategoryService.create(userId, request.toDto());
        TemplateCategoryResponse response = TemplateCategoryResponse.of(categoryDto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(response));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "템플릿 카테고리 이름 수정", description = "인증된 사용자의 회사에 속한 템플릿 카테고리 이름을 수정합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공"),
            @ApiResponse(responseCode = "400", description = "검증 오류"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "404", description = "카테고리를 찾을 수 없음"),
            @ApiResponse(responseCode = "409", description = "회사 내 카테고리명 중복")
    })
    public ResponseEntity<RestResponse<TemplateCategoryResponse>> updateCategory(
            @Parameter(description = "카테고리 ID") @PathVariable Long id,
            @Valid @RequestBody TemplateCategoryUpdateRequest request,
            Authentication authentication) {

        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        TemplateCategoryDto categoryDto = templateCategoryService.update(userId, id, request.toDto());
        TemplateCategoryResponse response = TemplateCategoryResponse.of(categoryDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "템플릿 카테고리 목록 조회", description = "인증된 사용자의 회사에 속한 템플릿 카테고리를 페이지네이션으로 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음")
    })
    public ResponseEntity<RestResponse<PageResponse<TemplateCategoryResponse>>> listCategories(
            @Parameter(description = "페이지네이션 및 정렬 파라미터") Pageable pageable,
            Authentication authentication) {

        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        Page<TemplateCategoryDto> categoryPage = templateCategoryService.list(userId, pageable);
        List<TemplateCategoryResponse> results = categoryPage.getContent().stream()
                .map(TemplateCategoryResponse::of)
                .collect(Collectors.toList());
        PageResponse<TemplateCategoryResponse> pageResponse = PageResponse.of(categoryPage, results);

        return ResponseEntity.ok(RestResponse.success(pageResponse));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "템플릿 카테고리 삭제", description = "인증된 사용자의 회사에 속한 템플릿 카테고리를 삭제합니다. 연결된 회의록 양식은 삭제하지 않고 카테고리 없음 상태로 변경합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "삭제 성공"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음"),
            @ApiResponse(responseCode = "404", description = "카테고리를 찾을 수 없음")
    })
    public ResponseEntity<RestResponse<Void>> deleteCategory(
            @Parameter(description = "카테고리 ID") @PathVariable Long id,
            Authentication authentication) {

        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        templateCategoryService.delete(userId, id);

        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(RestResponse.success());
    }
}
