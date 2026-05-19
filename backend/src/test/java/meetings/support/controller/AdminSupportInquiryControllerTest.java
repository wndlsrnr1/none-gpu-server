package meetings.support.controller;

import io.jsonwebtoken.Claims;
import meetings.common.controller.RestResponse;
import meetings.support.controller.model.AdminSupportInquiryResponse;
import meetings.support.controller.model.SupportInquiryAnswerRequest;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.service.AdminSupportInquiryService;
import meetings.support.service.model.SupportInquiryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminSupportInquiryControllerTest {

    @Mock
    private AdminSupportInquiryService adminSupportInquiryService;

    @InjectMocks
    private AdminSupportInquiryController adminSupportInquiryController;

    private Long adminUserId;
    private Long inquiryId;
    private Authentication authentication;
    private SupportInquiryDto answeredInquiryDto;

    @BeforeEach
    void setUp() {
        adminUserId = 99L;
        inquiryId = 10L;

        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(adminUserId);
        authentication = mock(Authentication.class);
        when(authentication.getDetails()).thenReturn(claims);

        answeredInquiryDto = SupportInquiryDto.builder()
                .id(inquiryId)
                .userId(1L)
                .userEmail("user@example.com")
                .title("문의 제목")
                .content("문의 내용")
                .status(SupportInquiryStatus.ANSWERED)
                .answer("답변 내용")
                .answeredByUserId(adminUserId)
                .answeredAt(LocalDateTime.of(2026, 4, 27, 11, 0))
                .createdAt(LocalDateTime.of(2026, 4, 27, 10, 0))
                .build();
    }

    @Test
    void answerInquiry_returnsAnsweredInquiry() {
        SupportInquiryAnswerRequest request = new SupportInquiryAnswerRequest("답변 내용");
        when(adminSupportInquiryService.answerInquiry(eq(adminUserId), eq(inquiryId), any()))
                .thenReturn(answeredInquiryDto);

        ResponseEntity<RestResponse<AdminSupportInquiryResponse>> response =
                adminSupportInquiryController.answerInquiry(inquiryId, request, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody().getStatus()).isEqualTo(SupportInquiryStatus.ANSWERED);
        assertThat(response.getBody().getBody().getAnswer()).isEqualTo("답변 내용");
        assertThat(response.getBody().getBody().getAnsweredByUserId()).isEqualTo(adminUserId);
        verify(adminSupportInquiryService).answerInquiry(eq(adminUserId), eq(inquiryId), any());
    }
}
