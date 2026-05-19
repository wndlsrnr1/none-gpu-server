package meetings.admin.notice.controller;

import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.admin.notice.controller.model.AdminNoticeBulkDeleteRequest;
import meetings.admin.notice.controller.model.AdminNoticeCreateRequest;
import meetings.admin.notice.controller.model.AdminNoticeUpdateRequest;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.notice.controller.model.NoticeResponse;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.service.NoticeService;
import meetings.notice.service.model.NoticeDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
 * Admin notice management API controller.
 */
@RestController
@RequestMapping("/api/v1/admin/notices")
@RequiredArgsConstructor
@Tag(name = "admin/notices", description = "Admin notice management API")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNoticeController {

    private final NoticeService noticeService;

    @PostMapping
    @Operation(summary = "공지 생성 (관리자) / Create notice (admin)", description = "관리자가 공지를 생성합니다. / Admin creates a notice.")
    public ResponseEntity<RestResponse<NoticeResponse>> createNotice(
            @Valid @RequestBody AdminNoticeCreateRequest request,
            Authentication authentication) {
        NoticeDto notice = noticeService.create(request.toDto(), resolveUserId(authentication));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(NoticeResponse.of(notice)));
    }

    @GetMapping
    @Operation(summary = "공지 목록 조회 (관리자) / List notices (admin)", description = "관리자가 공지 목록을 검색, 필터링, 페이지네이션하여 조회합니다. / Admin retrieves paginated notices with filtering.")
    public RestResponse<PageResponse<NoticeResponse>> listNotices(
            @Parameter(description = "공지 카테고리 코드 / Notice category code") @RequestParam(required = false) String category,
            @Parameter(description = "공지 대상 / Notice audience") @RequestParam(required = false) NoticeAudience audience,
            @Parameter(description = "검색어 / Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "상단 고정 여부 / Pinned state") @RequestParam(required = false) Boolean isPinned,
            @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable) {
        Page<NoticeDto> noticePage = noticeService.listAdminNotices(category, audience, keyword, isPinned, pageable);
        List<NoticeResponse> results = noticePage.getContent().stream()
                .map(NoticeResponse::of)
                .collect(Collectors.toList());

        return RestResponse.success(PageResponse.of(noticePage, results));
    }

    @GetMapping("/{noticeId}")
    @Operation(summary = "공지 상세 조회 (관리자) / Get notice detail (admin)", description = "관리자가 공지 상세를 조회합니다. / Admin retrieves notice detail.")
    public RestResponse<NoticeResponse> getNotice(
            @Parameter(description = "공지 공개 ID / Notice public ID") @PathVariable String noticeId) {
        return RestResponse.success(NoticeResponse.of(noticeService.getAdminNotice(noticeId)));
    }

    @PutMapping("/{noticeId}")
    @Operation(summary = "공지 수정 (관리자) / Update notice (admin)", description = "관리자가 공지를 수정합니다. / Admin updates a notice.")
    public RestResponse<NoticeResponse> updateNotice(
            @Parameter(description = "공지 공개 ID / Notice public ID") @PathVariable String noticeId,
            @Valid @RequestBody AdminNoticeUpdateRequest request,
            Authentication authentication) {
        NoticeDto notice = noticeService.update(noticeId, request.toDto(), resolveUserId(authentication));
        return RestResponse.success(NoticeResponse.of(notice));
    }

    @DeleteMapping("/{noticeId}")
    @Operation(summary = "공지 삭제 (관리자) / Delete notice (admin)", description = "관리자가 공지를 삭제합니다. / Admin deletes a notice.")
    public ResponseEntity<RestResponse<Void>> deleteNotice(
            @Parameter(description = "공지 공개 ID / Notice public ID") @PathVariable String noticeId) {
        noticeService.delete(noticeId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(RestResponse.success());
    }

    @PostMapping("/bulk-delete")
    @Operation(summary = "공지 일괄 삭제 (관리자) / Bulk delete notices (admin)", description = "관리자가 선택한 공지를 일괄 삭제합니다. / Admin bulk deletes selected notices.")
    public ResponseEntity<RestResponse<Void>> bulkDelete(
            @Valid @RequestBody AdminNoticeBulkDeleteRequest request) {
        noticeService.bulkDelete(request.getIds());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(RestResponse.success());
    }

    private Long resolveUserId(Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof Claims) {
            return JwtAuthenticationUtils.getUserId(authentication);
        }
        return null;
    }
}
