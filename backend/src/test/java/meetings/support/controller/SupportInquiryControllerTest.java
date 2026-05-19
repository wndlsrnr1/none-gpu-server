package meetings.support.controller;

import io.jsonwebtoken.Claims;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.support.controller.model.SupportInquiryCreateRequest;
import meetings.support.controller.model.SupportInquiryResponse;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.service.SupportInquiryService;
import meetings.support.service.model.SupportInquiryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupportInquiryControllerTest {

    @Mock
    private SupportInquiryService supportInquiryService;

    @InjectMocks
    private SupportInquiryController supportInquiryController;

    private Long userId;
    private Authentication authentication;
    private SupportInquiryDto inquiryDto;

    @BeforeEach
    void setUp() {
        userId = 1L;
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);
        authentication = mock(Authentication.class);
        when(authentication.getDetails()).thenReturn(claims);

        inquiryDto = SupportInquiryDto.builder()
                .id(10L)
                .userId(userId)
                .userEmail("user@example.com")
                .title("문의 제목")
                .content("문의 내용")
                .status(SupportInquiryStatus.PENDING)
                .answer(null)
                .createdAt(LocalDateTime.of(2026, 4, 27, 10, 0))
                .build();
    }

    @Test
    void listMyInquiries_returnsPageResponse() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<SupportInquiryDto> page = new PageImpl<>(List.of(inquiryDto), pageable, 1);
        when(supportInquiryService.listMyInquiries(userId, pageable)).thenReturn(page);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/support-inquiries");
        request.setMethod("GET");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ResponseEntity<RestResponse<PageResponse<SupportInquiryResponse>>> response =
                supportInquiryController.listMyInquiries(pageable, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody().getCount()).isEqualTo(1);
        assertThat(response.getBody().getBody().getResults().get(0).getTitle()).isEqualTo("문의 제목");
        verify(supportInquiryService).listMyInquiries(userId, pageable);
    }

    @Test
    void createInquiry_returnsCreatedInquiry() {
        SupportInquiryCreateRequest request = new SupportInquiryCreateRequest("문의 제목", "문의 내용");
        when(supportInquiryService.createInquiry(eq(userId), any())).thenReturn(inquiryDto);

        ResponseEntity<RestResponse<SupportInquiryResponse>> response =
                supportInquiryController.createInquiry(request, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody().getStatus()).isEqualTo(SupportInquiryStatus.PENDING);
        verify(supportInquiryService).createInquiry(eq(userId), any());
    }
}
