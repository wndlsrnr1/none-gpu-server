package meetings.support.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.support.controller.model.SupportInquiryCreateRequest;
import meetings.support.controller.model.SupportInquiryResponse;
import meetings.support.service.SupportInquiryService;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/support-inquiries")
@RequiredArgsConstructor
@Tag(name = "support-inquiries", description = "1:1 inquiry API")
public class SupportInquiryController {

    private final SupportInquiryService supportInquiryService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "내 1:1 문의 목록 조회 / List my support inquiries")
    public ResponseEntity<RestResponse<PageResponse<SupportInquiryResponse>>> listMyInquiries(
            Pageable pageable,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        Page<SupportInquiryDto> inquiryPage = supportInquiryService.listMyInquiries(userId, pageable);
        List<SupportInquiryResponse> results = inquiryPage.getContent().stream()
                .map(SupportInquiryResponse::of)
                .toList();
        return ResponseEntity.ok(RestResponse.success(PageResponse.of(inquiryPage, results)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "내 1:1 문의 상세 조회 / Get my support inquiry")
    public ResponseEntity<RestResponse<SupportInquiryResponse>> getMyInquiry(
            @PathVariable Long id,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        SupportInquiryDto inquiry = supportInquiryService.getMyInquiry(userId, id);
        return ResponseEntity.ok(RestResponse.success(SupportInquiryResponse.of(inquiry)));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "1:1 문의 등록 / Create support inquiry")
    public ResponseEntity<RestResponse<SupportInquiryResponse>> createInquiry(
            @Valid @RequestBody SupportInquiryCreateRequest request,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        SupportInquiryDto inquiry = supportInquiryService.createInquiry(userId, request.toDto());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RestResponse.success(SupportInquiryResponse.of(inquiry)));
    }
}
