package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.service.model.EmailAttachmentDto;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.List;

/**
 * 계정/회의록 알림 메일 발송 서비스이다. / Email delivery service for account and minutes notifications.
 *
 * <p>
 * 호출자/맥락: 계정 도메인(회원가입, 비밀번호 재설정)과 Minutes 비동기 파이프라인(완료/실패 알림)에서 호출된다.
 * 모든 메일 발송은 `@Async`로 실행되어 사용자 요청 스레드를 오래 점유하지 않도록 설계되어 있다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>템플릿 엔진(Thymeleaf)으로 HTML 메일 본문 생성</li>
 *   <li>JavaMailSender를 통한 메일 전송 시도</li>
 *   <li>전송 실패를 로깅하고 호출 흐름에는 예외를 전파하지 않음</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service Caller -> EmailService -> TemplateEngine -> JavaMailSender -> SMTP
 *
 * <p>
 * 부작용: 외부 SMTP 통신 발생, 애플리케이션 로그 기록
 *
 * <p>
 * 아주 친절한 설명: 이 서비스는 "메일 발송 시도"를 맡는다.
 * 메일 서버가 일시적으로 실패해도 비즈니스 작업(회원가입/회의록 상태)은 유지되도록 예외를 삼켜서 처리한다.
 * 따라서 호출자는 메일 성공 여부와 무관하게 본 흐름을 계속 진행할 수 있다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private static final String MEETING_FLOW_LOGO_CONTENT_ID = "meetingFlowLogo";
    private static final String MEETING_FLOW_LOGO_CONTENT_TYPE = "image/png";
    private static final String PASSWORD_RESET_EMAIL_SUBJECT = "[Meeting Flow] 비밀번호 재설정";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    private String emailLogoResourcePath = "email/meeting-flow-logo.png";

    /**
     * 회원가입 인증 코드를 메일로 전송한다.
     *
     * <p>
     * 호출자/맥락: 회원가입 인증 코드 발급 로직에서 호출된다.
     *
     * <p>
     * 데이터 흐름: email/code -> verification-email 템플릿 렌더링 -> SMTP 전송
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 사용자에게 1회용 인증 코드를 보내는 단계다.
     * 전송 실패 시 예외를 던지지 않고 로그만 남긴다.
     * 그래서 가입 프로세스는 메일 인프라 장애와 느슨하게 결합된다.
     *
     * @param email 수신자 이메일 주소 (null/blank 비권장)
     * @param code 인증 코드 문자열
     */
    @Async
    public void sendVerificationEmail(String email, String code) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = createHtmlMessageHelper(message);

            helper.setTo(email);
            helper.setSubject("Email Verification Code");

            Context context = createEmailContext();
            context.setVariable("code", code);
            String htmlContent = templateEngine.process("email/verification-email", context);

            helper.setText(htmlContent, true);
            addMeetingFlowLogoInline(helper);

            mailSender.send(message);
            log.info("Verification email sent successfully. email={}", email);
        } catch (MessagingException e) {
            log.error("Failed to send verification email. email={}", email, e);
        }
    }

    /**
     * 비밀번호 재설정 링크 메일을 전송한다.
     *
     * <p>
     * 호출자/맥락: 비밀번호 재설정 토큰 발급 후 사용자에게 링크를 전달할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: email/resetUrl -> password-reset-email 템플릿 렌더링 -> SMTP 전송
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 사용자는 이 링크를 눌러 비밀번호를 다시 설정한다.
     * 링크 전송 실패는 보안 토큰의 유효성 로직과 분리되어 처리된다.
     *
     * @param email 수신자 이메일 주소
     * @param resetUrl 토큰이 포함된 비밀번호 재설정 URL
     */
    @Async
    public void sendPasswordResetEmail(String email, String resetUrl) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = createHtmlMessageHelper(message);

            helper.setTo(email);
            helper.setSubject(PASSWORD_RESET_EMAIL_SUBJECT);

            Context context = createEmailContext();
            context.setVariable("resetUrl", resetUrl);
            String htmlContent = templateEngine.process("email/password-reset-email", context);

            helper.setText(htmlContent, true);
            addMeetingFlowLogoInline(helper);

            mailSender.send(message);
            log.info("Password reset email sent successfully. email={}", email);
        } catch (MessagingException e) {
            log.error("Failed to send password reset email. email={}", email, e);
        }
    }

    /**
     * 비동기 회의록 생성 완료 알림 메일을 전송한다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPipelineServiceImpl`가 작업 성공(SUCCEEDED)으로 확정될 때 호출한다.
     *
     * <p>
     * 데이터 흐름: jobId/minutesId/title -> minutes-completion-email 템플릿 -> SMTP 전송
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 사용자는 메일에서 완료 사실과 회의록 식별 정보를 확인한다.
     * 메일 전송 실패는 상태 롤백을 일으키지 않도록 예외를 내부에서 처리한다.
     *
     * @param email 수신자 이메일 주소
     * @param jobId 비동기 작업 ID
     * @param minutesId 생성된 회의록 ID
     * @param minutesTitle 생성된 회의록 제목
     */
    @Async
    public void sendMinutesCompletionEmail(String email, Long jobId, Long minutesId, String minutesTitle) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = createHtmlMessageHelper(message);

            helper.setTo(email);
            helper.setSubject("Meeting Minutes Completed");

            Context context = createEmailContext();
            context.setVariable("jobId", jobId);
            context.setVariable("minutesId", minutesId);
            context.setVariable("minutesTitle", minutesTitle);
            String htmlContent = templateEngine.process("email/minutes-completion-email", context);

            helper.setText(htmlContent, true);
            addMeetingFlowLogoInline(helper);

            mailSender.send(message);
            log.info("Minutes completion email sent successfully. email={}, jobId={}", email, jobId);
        } catch (Exception e) {
            log.error("Failed to send minutes completion email. email={}, jobId={}", email, jobId, e);
        }
    }

    /**
     * 비동기 회의록 생성 실패 알림 메일을 전송한다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPipelineServiceImpl`가 실패(FAILED) 상태를 확정할 때 호출한다.
     *
     * <p>
     * 데이터 흐름: jobId/errorMessage -> minutes-failure-email 템플릿 -> SMTP 전송
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 실패 원인을 사용자에게 전달해 재시도 판단을 돕는다.
     * 메일 발송이 실패해도 작업 실패 상태 자체는 유지된다.
     *
     * @param email 수신자 이메일 주소
     * @param jobId 비동기 작업 ID
     * @param errorMessage 실패 원인 메시지
     */
    @Async
    public void sendMinutesFailureEmail(String email, Long jobId, String errorMessage) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = createHtmlMessageHelper(message);

            helper.setTo(email);
            helper.setSubject("Meeting Minutes Processing Failed");

            Context context = createEmailContext();
            context.setVariable("jobId", jobId);
            context.setVariable("errorMessage", errorMessage);
            String htmlContent = templateEngine.process("email/minutes-failure-email", context);

            helper.setText(htmlContent, true);
            addMeetingFlowLogoInline(helper);

            mailSender.send(message);
            log.info("Minutes failure email sent successfully. email={}, jobId={}", email, jobId);
        } catch (Exception e) {
            log.error("Failed to send minutes failure email. email={}, jobId={}", email, jobId, e);
        }
    }

    /**
     * 회의록 문서(PDF/DOCX/HWP)를 첨부해 동기로 메일을 발송한다.
     *
     * @param to 수신자 이메일
     * @param minutesTitle 회의록 제목
     * @param attachments 첨부 파일 목록
     * @return 전송 성공 시 true, 실패 시 false
     */
    public boolean sendMinutesDocumentsEmailSync(String to, String minutesTitle, List<EmailAttachmentDto> attachments) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = createHtmlMessageHelper(message);

            helper.setTo(to);
            helper.setSubject("[회의록] 문서 전달");

            Context context = createEmailContext();
            context.setVariable("minutesTitle", minutesTitle);
            String htmlContent = templateEngine.process("email/minutes-documents-email", context);
            helper.setText(htmlContent, true);
            addMeetingFlowLogoInline(helper);

            if (attachments != null) {
                for (EmailAttachmentDto attachment : attachments) {
                    if (attachment == null || attachment.getContent() == null || attachment.getFileName() == null) {
                        continue;
                    }
                    helper.addAttachment(
                            attachment.getFileName(),
                            new ByteArrayResource(attachment.getContent()),
                            attachment.getContentType()
                    );
                }
            }

            mailSender.send(message);
            log.info("Minutes documents email sent successfully. to={}", to);
            return true;
        } catch (MessagingException e) {
            log.error("Failed to send minutes documents email. to={}", to, e);
            return false;
        } catch (RuntimeException e) {
            log.error("Unexpected error while sending minutes documents email. to={}", to, e);
            return false;
        }
    }

    private Context createEmailContext() {
        return new Context();
    }

    private MimeMessageHelper createHtmlMessageHelper(MimeMessage message) throws MessagingException {
        return new MimeMessageHelper(message, true, "UTF-8");
    }

    private void addMeetingFlowLogoInline(MimeMessageHelper helper) throws MessagingException {
        ClassPathResource logoResource = new ClassPathResource(emailLogoResourcePath);
        if (!logoResource.exists()) {
            throw new MessagingException("Meeting Flow email logo resource not found: " + emailLogoResourcePath);
        }
        helper.addInline(
                MEETING_FLOW_LOGO_CONTENT_ID,
                logoResource,
                MEETING_FLOW_LOGO_CONTENT_TYPE
        );
    }
}
