package meetings.notice.controller;

import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.UserType;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.notice.controller.model.NoticeCategoryOptionResponse;
import meetings.notice.controller.model.NoticeResponse;
import meetings.notice.service.NoticeCategoryService;
import meetings.notice.service.NoticeService;
import meetings.notice.service.model.NoticeCategoryDto;
import meetings.notice.service.model.NoticeDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Public notice read API controller.
 */
@RestController
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
@Tag(name = "notices", description = "Notice read API")
public class NoticeController {

    private final NoticeService noticeService;
    private final NoticeCategoryService noticeCategoryService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "공지 목록 조회 / List notices", description = "공지 목록을 검색, 필터링, 페이지네이션하여 조회합니다. / Retrieves paginated notices with filtering.")
    public RestResponse<PageResponse<NoticeResponse>> listNotices(
            @Parameter(description = "공지 카테고리 코드 / Notice category code") @RequestParam(required = false) String category,
            @Parameter(description = "검색어 / Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable,
            Authentication authentication) {
        Page<NoticeDto> noticePage = noticeService.listPublicNotices(
                category,
                keyword,
                resolveUserType(authentication),
                pageable);
        List<NoticeResponse> results = noticePage.getContent().stream()
                .map(NoticeResponse::of)
                .collect(Collectors.toList());

        return RestResponse.success(PageResponse.of(noticePage, results));
    }

    @GetMapping("/categories")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "공지 카테고리 목록 조회 / List notice categories", description = "공지 필터에 사용할 활성 카테고리 목록을 조회합니다. / Retrieves active notice categories for filters.")
    public RestResponse<List<NoticeCategoryOptionResponse>> listCategories() {
        List<NoticeCategoryDto> categoryDtos = noticeCategoryService.listPublicCategories();
        List<NoticeCategoryOptionResponse> results = categoryDtos.stream()
                .map(NoticeCategoryOptionResponse::of)
                .collect(Collectors.toList());

        return RestResponse.success(results);
    }

    @GetMapping("/{noticeId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "공지 상세 조회 / Get notice detail", description = "공지 식별자로 공지 상세를 조회합니다. / Retrieves notice detail by public ID.")
    public RestResponse<NoticeResponse> getNotice(
            @Parameter(description = "공지 공개 ID / Notice public ID") @PathVariable String noticeId,
            Authentication authentication) {
        NoticeDto notice = noticeService.getPublicNotice(noticeId, resolveUserType(authentication));
        return RestResponse.success(NoticeResponse.of(notice));
    }

    private UserType resolveUserType(Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof Claims) {
            Claims claims = (Claims) authentication.getDetails();
            String type = claims.get("type", String.class);
            if (UserType.ADMIN.name().equals(type)) {
                return UserType.ADMIN;
            }
        }
        return UserType.USER;
    }
}
