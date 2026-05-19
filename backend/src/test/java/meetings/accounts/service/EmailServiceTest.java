package meetings.accounts.service;

import jakarta.mail.internet.MimeMessage;
import jakarta.mail.Session;
import meetings.accounts.service.model.EmailAttachmentDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    private static final String LOGO_CONTENT_ID = "meetingFlowLogo";
    private static final String LOGO_CID_SOURCE = "cid:" + LOGO_CONTENT_ID;
    private static final String INLINE_LOGO_HTML = "<html><img src=\"" + LOGO_CID_SOURCE + "\" alt=\"Meeting Flow\"></html>";

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private TemplateEngine templateEngine;

    @InjectMocks
    private EmailService emailService;

    @Test
    @DisplayName("sendVerificationEmail renders template with CID inline logo and sends mail")
    void sendVerificationEmail_sendsMailWithCidInlineLogo() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/verification-email"), any()))
                .thenReturn(INLINE_LOGO_HTML);

        assertThatCode(() -> emailService.sendVerificationEmail("user@test.com", "12345"))
                .doesNotThrowAnyException();

        verify(templateEngine, times(1)).process(eq("email/verification-email"), any());
        verify(mailSender, times(1)).send(mimeMessage);
        assertInlineLogoAttached(mimeMessage);
    }

    @Test
    @DisplayName("sendPasswordResetEmail renders template with CID inline logo and sends mail")
    void sendPasswordResetEmail_sendsMailWithCidInlineLogo() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/password-reset-email"), any()))
                .thenReturn(INLINE_LOGO_HTML);

        assertThatCode(() -> emailService.sendPasswordResetEmail("user@test.com", "https://example.com/reset"))
                .doesNotThrowAnyException();

        verify(templateEngine, times(1)).process(eq("email/password-reset-email"), any());
        verify(mailSender, times(1)).send(mimeMessage);
        assertThat(mimeMessage.getSubject()).isEqualTo("[Meeting Flow] 비밀번호 재설정");
        assertInlineLogoAttached(mimeMessage);
    }

    @Test
    @DisplayName("sendMinutesCompletionEmail renders template with CID inline logo and sends mail")
    void sendMinutesCompletionEmail_sendsMailWithCidInlineLogo() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/minutes-completion-email"), any()))
                .thenReturn(INLINE_LOGO_HTML);

        emailService.sendMinutesCompletionEmail("user@test.com", 11L, 22L, "Weekly Minutes");

        verify(templateEngine, times(1)).process(eq("email/minutes-completion-email"), any());
        verify(mailSender, times(1)).send(mimeMessage);
        assertInlineLogoAttached(mimeMessage);
    }

    @Test
    @DisplayName("sendMinutesFailureEmail swallows send exceptions")
    void sendMinutesFailureEmail_doesNotThrowWhenMailSendFails() {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/minutes-failure-email"), any()))
                .thenReturn("<html>fail</html>");
        doThrow(new RuntimeException("smtp down")).when(mailSender).send(mimeMessage);

        emailService.sendMinutesFailureEmail("user@test.com", 33L, "error");

        verify(templateEngine, times(1)).process(eq("email/minutes-failure-email"), any());
        verify(mailSender, times(1)).send(mimeMessage);
    }

    @Test
    @DisplayName("sendMinutesDocumentsEmailSync sends mail with attachments and CID inline logo")
    void sendMinutesDocumentsEmailSync_sendsAttachmentsWithCidInlineLogo() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/minutes-documents-email"), any()))
                .thenReturn(INLINE_LOGO_HTML);

        boolean sent = emailService.sendMinutesDocumentsEmailSync(
                "user@test.com",
                "주간 회의",
                List.of(
                        EmailAttachmentDto.builder()
                                .fileName("minutes-1.pdf")
                                .contentType("application/pdf")
                                .content("pdf".getBytes())
                                .build(),
                        EmailAttachmentDto.builder()
                                .fileName("minutes-1.docx")
                                .contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                                .content("docx".getBytes())
                                .build(),
                        EmailAttachmentDto.builder()
                                .fileName("minutes-1.hwp")
                                .contentType("application/x-hwp")
                                .content("hwp".getBytes())
                                .build()
                )
        );

        assertThat(sent).isTrue();
        verify(templateEngine, times(1)).process(eq("email/minutes-documents-email"), any());
        verify(mailSender, times(1)).send(mimeMessage);
        assertInlineLogoAttached(mimeMessage);
        String rawMessage = rawMessage(mimeMessage);
        assertThat(rawMessage).contains(
                "Content-Disposition: attachment; filename=minutes-1.pdf",
                "Content-Disposition: attachment; filename=minutes-1.docx",
                "Content-Disposition: attachment; filename=minutes-1.hwp"
        );
    }

    @Test
    @DisplayName("sendVerificationEmail swallows inline logo attachment failure")
    void sendVerificationEmail_doesNotThrowWhenInlineLogoAttachmentFails() {
        ReflectionTestUtils.setField(emailService, "emailLogoResourcePath", "email/missing-logo.png");
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/verification-email"), any()))
                .thenReturn(INLINE_LOGO_HTML);

        assertThatCode(() -> emailService.sendVerificationEmail("user@test.com", "12345"))
                .doesNotThrowAnyException();

        verify(templateEngine, times(1)).process(eq("email/verification-email"), any());
        verify(mailSender, times(0)).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("sendMinutesDocumentsEmailSync returns false when send fails")
    void sendMinutesDocumentsEmailSync_returnsFalseWhenFailed() {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/minutes-documents-email"), any()))
                .thenReturn("<html>documents</html>");
        doThrow(new RuntimeException("smtp down")).when(mailSender).send(mimeMessage);

        boolean sent = emailService.sendMinutesDocumentsEmailSync(
                "user@test.com",
                "주간 회의",
                List.of()
        );

        assertThat(sent).isFalse();
        verify(mailSender, times(1)).send(mimeMessage);
    }

    private void assertInlineLogoAttached(MimeMessage mimeMessage) throws Exception {
        String rawMessage = rawMessage(mimeMessage);
        assertThat(rawMessage).contains(
                "src=\"cid:meetingFlowLogo\"",
                "Content-ID: <meetingFlowLogo>",
                "Content-Type: image/png",
                "Content-Disposition: inline"
        );
    }

    private String rawMessage(MimeMessage mimeMessage) throws Exception {
        mimeMessage.saveChanges();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        mimeMessage.writeTo(outputStream);
        return outputStream.toString(StandardCharsets.UTF_8);
    }
}
