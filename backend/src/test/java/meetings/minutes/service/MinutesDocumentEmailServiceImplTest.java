package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.service.EmailService;
import meetings.accounts.service.model.EmailAttachmentDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.validator.MinutesDocumentAccessValidator;
import meetings.session.entity.Session;
import meetings.storage.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesDocumentEmailServiceImplTest {

    @Mock
    private MinutesRepository minutesRepository;

    @Mock
    private MinutesDocumentService minutesDocumentService;

    @Mock
    private MinutesDocumentAccessValidator minutesDocumentAccessValidator;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private MinutesDocumentEmailServiceImpl service;

    private User user;
    private Minutes minutes;

    @BeforeEach
    void setUp() {
        user = User.builder().email("owner@example.com").username("owner").password("pw").build();
        user.setId(7L);

        Company company = Company.builder().name("ACME").build();
        company.setId(99L);

        Session session = Session.builder().company(company).createdBy(user).build();
        session.setId(11L);

        minutes = Minutes.builder().session(session).createdBy(user).title("주간 회의록").build();
        minutes.setId(100L);
        minutes.setMeetingAt(LocalDateTime.of(2026, 2, 27, 8, 24));
    }

    @Test
    @DisplayName("minutesId 기준으로 PDF/DOCX/HWP를 첨부해 수신자별 개별 발송하고 부분성공을 반환한다")
    void sendByMinutesId_returnsPartialResult() {
        MinutesDocumentResultDto pdf = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(501L)
                .format(MinutesDocumentFormat.PDF)
                .build();
        MinutesDocumentResultDto docx = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(502L)
                .format(MinutesDocumentFormat.DOCX)
                .build();
        MinutesDocumentResultDto hwp = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(503L)
                .format(MinutesDocumentFormat.HWP)
                .build();

        when(minutesRepository.findById(100L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentService.putAllByMinutesId(user, 100L)).thenReturn(List.of(pdf, docx, hwp));
        when(fileStorageService.getFileContent(501L)).thenReturn(new ByteArrayResource("pdf".getBytes()));
        when(fileStorageService.getFileContent(502L)).thenReturn(new ByteArrayResource("docx".getBytes()));
        when(fileStorageService.getFileContent(503L)).thenReturn(new ByteArrayResource("hwp".getBytes()));
        when(emailService.sendMinutesDocumentsEmailSync(eq("a@test.com"), eq("주간 회의록"), any())).thenReturn(true);
        when(emailService.sendMinutesDocumentsEmailSync(eq("b@test.com"), eq("주간 회의록"), any())).thenReturn(false);

        MinutesDocumentEmailSendResultDto result = service.sendByMinutesId(
                user,
                100L,
                List.of("A@test.com", "a@test.com", " b@test.com ")
        );

        assertThat(result.getRequestedRecipients()).containsExactly("a@test.com", "b@test.com");
        assertThat(result.getSentRecipients()).containsExactly("a@test.com");
        assertThat(result.getFailedRecipients()).containsExactly("b@test.com");

        ArgumentCaptor<List<EmailAttachmentDto>> attachmentsCaptor = ArgumentCaptor.forClass(List.class);
        verify(emailService).sendMinutesDocumentsEmailSync(eq("a@test.com"), eq("주간 회의록"), attachmentsCaptor.capture());
        List<EmailAttachmentDto> attachments = attachmentsCaptor.getValue();
        assertThat(attachments).hasSize(3);
        assertThat(attachments.get(0).getFileName()).isEqualTo("주간 회의록_2602270824.pdf");
        assertThat(attachments.get(1).getFileName()).isEqualTo("주간 회의록_2602270824.docx");
        assertThat(attachments.get(2).getFileName()).isEqualTo("주간 회의록_2602270824.hwp");
        verify(minutesDocumentService).putAllByMinutesId(user, 100L);
        verify(minutesDocumentService, never()).getOrCreateByMinutesId(any(), any(), any());
    }

    @Test
    @DisplayName("meetingAt이 없으면 createdAt 기반 타임스탬프를 첨부 파일명에 사용한다")
    void sendByMinutesId_usesCreatedAt_whenMeetingAtMissing() {
        minutes.setMeetingAt(null);
        minutes.setCreatedAt(LocalDateTime.of(2026, 1, 3, 4, 5));

        MinutesDocumentResultDto pdf = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(501L)
                .format(MinutesDocumentFormat.PDF)
                .build();
        MinutesDocumentResultDto docx = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(502L)
                .format(MinutesDocumentFormat.DOCX)
                .build();
        MinutesDocumentResultDto hwp = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(503L)
                .format(MinutesDocumentFormat.HWP)
                .build();

        when(minutesRepository.findById(100L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentService.putAllByMinutesId(user, 100L)).thenReturn(List.of(pdf, docx, hwp));
        when(fileStorageService.getFileContent(501L)).thenReturn(new ByteArrayResource("pdf".getBytes()));
        when(fileStorageService.getFileContent(502L)).thenReturn(new ByteArrayResource("docx".getBytes()));
        when(fileStorageService.getFileContent(503L)).thenReturn(new ByteArrayResource("hwp".getBytes()));
        when(emailService.sendMinutesDocumentsEmailSync(eq("a@test.com"), eq("주간 회의록"), any())).thenReturn(true);

        service.sendByMinutesId(user, 100L, List.of("a@test.com"));

        ArgumentCaptor<List<EmailAttachmentDto>> attachmentsCaptor = ArgumentCaptor.forClass(List.class);
        verify(emailService).sendMinutesDocumentsEmailSync(eq("a@test.com"), eq("주간 회의록"), attachmentsCaptor.capture());
        List<EmailAttachmentDto> attachments = attachmentsCaptor.getValue();
        assertThat(attachments).hasSize(3);
        assertThat(attachments.get(0).getFileName()).isEqualTo("주간 회의록_2601030405.pdf");
        assertThat(attachments.get(1).getFileName()).isEqualTo("주간 회의록_2601030405.docx");
        assertThat(attachments.get(2).getFileName()).isEqualTo("주간 회의록_2601030405.hwp");
    }

    @Test
    @DisplayName("첨부 파일명은 제목 10자 제한과 금지문자 치환 규칙을 따른다")
    void sendByMinutesId_appliesTitleTruncateAndInvalidCharacterReplace() {
        minutes.setTitle("ABC/DEF:GHI?JKL");
        minutes.setMeetingAt(LocalDateTime.of(2026, 2, 27, 8, 24));

        MinutesDocumentResultDto pdf = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(501L)
                .format(MinutesDocumentFormat.PDF)
                .build();
        MinutesDocumentResultDto docx = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(502L)
                .format(MinutesDocumentFormat.DOCX)
                .build();
        MinutesDocumentResultDto hwp = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(503L)
                .format(MinutesDocumentFormat.HWP)
                .build();

        when(minutesRepository.findById(100L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentService.putAllByMinutesId(user, 100L)).thenReturn(List.of(pdf, docx, hwp));
        when(fileStorageService.getFileContent(501L)).thenReturn(new ByteArrayResource("pdf".getBytes()));
        when(fileStorageService.getFileContent(502L)).thenReturn(new ByteArrayResource("docx".getBytes()));
        when(fileStorageService.getFileContent(503L)).thenReturn(new ByteArrayResource("hwp".getBytes()));
        when(emailService.sendMinutesDocumentsEmailSync(eq("a@test.com"), eq("ABC/DEF:GHI?JKL"), any())).thenReturn(true);

        service.sendByMinutesId(user, 100L, List.of("a@test.com"));

        ArgumentCaptor<List<EmailAttachmentDto>> attachmentsCaptor = ArgumentCaptor.forClass(List.class);
        verify(emailService).sendMinutesDocumentsEmailSync(
                eq("a@test.com"),
                eq("ABC/DEF:GHI?JKL"),
                attachmentsCaptor.capture()
        );
        List<EmailAttachmentDto> attachments = attachmentsCaptor.getValue();
        assertThat(attachments).hasSize(3);
        assertThat(attachments.get(0).getFileName()).isEqualTo("ABC_DEF_GH_2602270824.pdf");
        assertThat(attachments.get(1).getFileName()).isEqualTo("ABC_DEF_GH_2602270824.docx");
        assertThat(attachments.get(2).getFileName()).isEqualTo("ABC_DEF_GH_2602270824.hwp");
    }

    @Test
    @DisplayName("수신자 목록이 비면 BAD_REQUEST를 반환한다")
    void sendByMinutesId_throwsBadRequest_whenRecipientsEmpty() {
        ClientException ex = assertThrows(ClientException.class,
                () -> service.sendByMinutesId(user, 100L, List.of(" ", "\t")));

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(minutesRepository, never()).findById(any());
    }

    @Test
    @DisplayName("put 결과에 HWP가 없으면 INTERNAL_SERVER_ERROR를 반환한다")
    void sendByMinutesId_throwsServerError_whenPutResultMissingHwp() {
        MinutesDocumentResultDto pdf = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(501L)
                .format(MinutesDocumentFormat.PDF)
                .build();
        MinutesDocumentResultDto docx = MinutesDocumentResultDto.builder()
                .minutesId(100L)
                .fileId(502L)
                .format(MinutesDocumentFormat.DOCX)
                .build();

        when(minutesRepository.findById(100L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentService.putAllByMinutesId(user, 100L)).thenReturn(List.of(pdf, docx));

        ServerException ex = assertThrows(ServerException.class,
                () -> service.sendByMinutesId(user, 100L, List.of("a@test.com")));

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        verify(emailService, never()).sendMinutesDocumentsEmailSync(any(), any(), any());
    }
}
