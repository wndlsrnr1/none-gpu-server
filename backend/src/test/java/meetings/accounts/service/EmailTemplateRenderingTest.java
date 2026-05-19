package meetings.accounts.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateRenderingTest {

    private static final String LOGO_CID_SOURCE = "cid:meetingFlowLogo";
    private static final String CURRENT_LOGO_URL = "https://example.com" + "/email/meeting-flow-logo.png";
    private static final String LEGACY_LOGO_URL = "https://example.com" + "/assets/email/meeting-flow-logo.png";

    private final ITemplateEngine templateEngine = createTemplateEngine();

    @Test
    @DisplayName("verification email renders Meeting Flow style with Gmail and Naver compatible markup")
    void verificationEmail_rendersCompatibleMeetingFlowStyle() {
        Context context = createContext();
        context.setVariable("code", "12345");

        String html = render("email/verification-email", context);

        assertCompatibleMeetingFlowHtml(html);
        assertThat(html).contains("이메일 인증번호", "12345", "10분간 유효");
        assertThat(html).contains(
                "background-color:#ffffff; border:1px solid #e3e8ef; border-radius:8px;",
                "color:#2b7fff"
        );
    }

    @Test
    @DisplayName("password reset email renders Meeting Flow style with reset URL fallback")
    void passwordResetEmail_rendersCompatibleMeetingFlowStyle() {
        Context context = createContext();
        context.setVariable("resetUrl", "https://example.com/reset-password?token=test");

        String html = render("email/password-reset-email", context);

        assertCompatibleMeetingFlowHtml(html);
        assertThat(html).contains(
                "비밀번호 재설정",
                "https://example.com/reset-password?token=test",
                "이 링크는 1시간 후 만료됩니다.",
                "본인이 요청한 것이 아니라면 이 메일은 무시하셔도 됩니다."
        );
        assertThat(html).contains(
                "background-color:#ffffff; border:1px solid #e3e8ef; border-radius:8px;",
                "background-color:#2b7fff; border-radius:8px;",
                "word-break:break-all; overflow-wrap:anywhere;"
        );
    }

    @Test
    @DisplayName("minutes completion email renders Meeting Flow style with job and minutes details")
    void minutesCompletionEmail_rendersCompatibleMeetingFlowStyle() {
        Context context = createContext();
        context.setVariable("jobId", 11L);
        context.setVariable("minutesId", 22L);
        context.setVariable("minutesTitle", "주간 회의");

        String html = render("email/minutes-completion-email", context);

        assertCompatibleMeetingFlowHtml(html);
        assertThat(html).contains("회의록 생성 완료", "11", "22", "주간 회의");
    }

    @Test
    @DisplayName("minutes failure email renders Meeting Flow style with failure details")
    void minutesFailureEmail_rendersCompatibleMeetingFlowStyle() {
        Context context = createContext();
        context.setVariable("jobId", 33L);
        context.setVariable("errorMessage", "STT 실패");

        String html = render("email/minutes-failure-email", context);

        assertCompatibleMeetingFlowHtml(html);
        assertThat(html).contains("회의록 생성 실패", "33", "STT 실패");
    }

    @Test
    @DisplayName("minutes documents email renders Meeting Flow style with minutes title")
    void minutesDocumentsEmail_rendersCompatibleMeetingFlowStyle() {
        Context context = createContext();
        context.setVariable("minutesTitle", "고객 미팅");

        String html = render("email/minutes-documents-email", context);

        assertCompatibleMeetingFlowHtml(html);
        assertThat(html).contains("회의록 문서", "고객 미팅");
    }

    private String render(String templateName, Context context) {
        return templateEngine.process(templateName, context);
    }

    private void assertCompatibleMeetingFlowHtml(String html) {
        String lowerHtml = html.toLowerCase();
        assertThat(html).contains(LOGO_CID_SOURCE, "Meeting Flow", "이 메일은 자동으로 발송된 메일입니다.");
        assertThat(html).doesNotContain(CURRENT_LOGO_URL, LEGACY_LOGO_URL);
        assertThat(lowerHtml).doesNotContain("<script", "<style", "display:flex", "fonts.googleapis", "@font-face");
        assertThat(lowerHtml).doesNotContain("<link");
    }

    private Context createContext() {
        return new Context();
    }

    private static ITemplateEngine createTemplateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
