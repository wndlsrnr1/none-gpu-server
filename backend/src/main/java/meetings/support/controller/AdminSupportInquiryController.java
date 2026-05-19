package meetings.support.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.support.controller.model.AdminSupportInquiryResponse;
import meetings.support.controller.model.SupportInquiryAnswerRequest;
import meetings.support.service.AdminSupportInquiryService;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/support-inquiries")
@RequiredArgsConstructor
@Tag(name = "admin/support-inquiries", description = "Admin support inquiry API")
public class AdminSupportInquiryController {

    private final AdminSupportInquiryService adminSupportInquiryService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "1:1 문의 목록 조회 (관리자) / List support inquiries (admin)")
    public ResponseEntity<RestResponse<PageResponse<AdminSupportInquiryResponse>>> listInquiries(Pageable pageable) {
        Page<SupportInquiryDto> inquiryPage = adminSupportInquiryService.listInquiries(pageable);
        List<AdminSupportInquiryResponse> results = inquiryPage.getContent().stream()
                .map(AdminSupportInquiryResponse::of)
                .toList();
        return ResponseEntity.ok(RestResponse.success(PageResponse.of(inquiryPage, results)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "1:1 문의 상세 조회 (관리자) / Get support inquiry (admin)")
    public ResponseEntity<RestResponse<AdminSupportInquiryResponse>> getInquiry(@PathVariable Long id) {
        SupportInquiryDto inquiry = adminSupportInquiryService.getInquiry(id);
        return ResponseEntity.ok(RestResponse.success(AdminSupportInquiryResponse.of(inquiry)));
    }

    @PatchMapping("/{id}/answer")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "1:1 문의 답변 등록 (관리자) / Answer support inquiry (admin)")
    public ResponseEntity<RestResponse<AdminSupportInquiryResponse>> answerInquiry(
            @PathVariable Long id,
            @Valid @RequestBody SupportInquiryAnswerRequest request,
            Authentication authentication) {
        Long adminUserId = JwtAuthenticationUtils.getUserId(authentication);
        SupportInquiryDto inquiry = adminSupportInquiryService.answerInquiry(adminUserId, id, request.toDto());
        return ResponseEntity.ok(RestResponse.success(AdminSupportInquiryResponse.of(inquiry)));
    }
}
