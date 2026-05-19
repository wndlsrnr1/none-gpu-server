package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.document.MinutesDocumentContextAssembler;
import meetings.minutes.service.document.layout.DocumentSectionPlanAssembler;
import meetings.minutes.service.document.layout.PdfPaginationEngine;
import meetings.minutes.service.document.layout.ViewPaginationEngine;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.MinutesDocxRenderer;
import meetings.minutes.service.document.renderer.MinutesHwpRenderer;
import meetings.minutes.service.document.renderer.MinutesPdfRenderer;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import meetings.minutes.service.model.MinutesDocumentGenerateRequestDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.validator.MinutesDocumentAccessValidator;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesDocumentServiceImplTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionValidator sessionValidator;

    @Mock
    private MinutesRepository minutesRepository;

    @Mock
    private MinutesDocumentRepository minutesDocumentRepository;

    @Mock
    private MinutesDocumentAccessValidator minutesDocumentAccessValidator;

    @Mock
    private MinutesDocumentContextAssembler contextAssembler;

    @Mock
    private DocumentSectionPlanAssembler sectionPlanAssembler;

    @Mock
    private ViewPaginationEngine paginationEngine;

    @Mock
    private PdfPaginationEngine pdfPaginationEngine;

    @Mock
    private MinutesPdfRenderer pdfRenderer;

    @Mock
    private MinutesDocxRenderer docxRenderer;

    @Mock
    private MinutesHwpRenderer hwpRenderer;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private FileLifecycleService fileLifecycleService;

    @Mock
    private StoragePaths storagePaths;

    @Mock
    private SttService sttService;

    @InjectMocks
    private MinutesDocumentServiceImpl service;

    private User user;
    private Session session;
    private Minutes minutes;
    private MinutesViewSnapshot snapshot;
    private DocumentSectionPlan sectionPlan;
    private List<DocumentPageModel> pages;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .email("owner@company.com")
                .username("owner")
                .password("pw")
                .build();
        user.setId(1L);

        Company company = Company.builder().name("ACME").build();
        company.setId(99L);

        session = Session.builder()
                .company(company)
                .createdBy(user)
                .build();
        session.setId(11L);

        minutes = Minutes.builder()
                .session(session)
                .createdBy(user)
                .title("제목")
                .build();
        minutes.setId(101L);

        snapshot = MinutesViewSnapshot.builder()
                .sessionId(11L)
                .minutesId(101L)
                .title("제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 9, 30))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of("홍길동"))
                .decisions(List.of("결정"))
                .schedules(List.of())
                .sectionOrders(List.of("summary"))
                .logoFileId(null)
                .logoPosition("top-left")
                .build();

        pages = List.of(DocumentPageModel.builder()
                .pageIndex(0)
                .firstPage(true)
                .lastPage(true)
                .sections(List.of())
                .build());

        sectionPlan = DocumentSectionPlan.builder()
                .sections(List.of())
                .build();

        lenient().when(sectionPlanAssembler.assemble(any(MinutesViewSnapshot.class))).thenReturn(sectionPlan);
        lenient().when(pdfPaginationEngine.paginate(any(MinutesViewSnapshot.class))).thenReturn(pages);
        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    @Test
    @DisplayName("PDF 생성 시 신규 파일 저장 후 문서 메타데이터를 저장한다")
    void generate_savesNewPdfDocument() {
        MinutesDocumentGenerateRequestDto request = MinutesDocumentGenerateRequestDto.builder()
                .sessionId(11L)
                .format(MinutesDocumentFormat.PDF)
                .build();

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();

        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new-file.pdf")
                .sizeBytes(100L)
                .extension("pdf")
                .build();
        storedFile.setId(77L);

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(contextAssembler.assemble(user, 11L)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new-file.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/new-file.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/new-file.pdf");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> {
            MinutesDocument document = invocation.getArgument(0);
            ReflectionTestUtils.setField(document, "id", 501L);
            ReflectionTestUtils.setField(document, "updatedAt", LocalDateTime.of(2026, 2, 17, 10, 0));
            return document;
        });

        MinutesDocumentResultDto result = service.generate(user, request);

        assertThat(result.getId()).isEqualTo(501L);
        assertThat(result.getSessionId()).isEqualTo(11L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.PDF);
        assertThat(result.getFileId()).isEqualTo(77L);
        assertThat(result.getMediaUrl()).isEqualTo("/media/sessions/11/minutes-documents/new-file.pdf");
        verify(pdfPaginationEngine).paginate(snapshot);
        verify(paginationEngine, never()).paginate(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DocumentPageModel>> pageCaptor = ArgumentCaptor.forClass(List.class);
        verify(pdfRenderer).render(eq(snapshot), pageCaptor.capture(), eq(null), eq(null), any(PdfRenderOptions.class));
        assertThat(pageCaptor.getValue()).isEqualTo(pages);
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("같은 session+format 문서가 있으면 putFile로 덮어쓴다")
    void generate_overwritesExistingDocumentBySessionAndFormat() {
        MinutesDocumentGenerateRequestDto request = MinutesDocumentGenerateRequestDto.builder()
                .sessionId(11L)
                .format(MinutesDocumentFormat.DOCX)
                .build();

        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/old.docx")
                .sizeBytes(90L)
                .extension("docx")
                .build();
        oldFile.setId(9L);

        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(88L)
                .format(MinutesDocumentFormat.DOCX)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 601L);

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.docx")
                .mimeType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .content("docx-content".getBytes())
                .build();

        File replacedFile = File.builder()
                .filePath("sessions/11/minutes-documents/replaced.docx")
                .sizeBytes(110L)
                .extension("docx")
                .build();
        replacedFile.setId(10L);

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(contextAssembler.assemble(user, 11L)).thenReturn(snapshot);
        when(docxRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.DOCX))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(9L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(10L).filePath("sessions/11/minutes-documents/replaced.docx").build());
        when(fileLifecycleService.requireAvailableFile(10L, "File")).thenReturn(replacedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/replaced.docx"))
                .thenReturn("/media/sessions/11/minutes-documents/replaced.docx");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.generate(user, request);

        assertThat(result.getSessionId()).isEqualTo(11L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.DOCX);
        assertThat(result.getFileId()).isEqualTo(10L);
        verify(pdfPaginationEngine, never()).paginate(snapshot);
        verify(paginationEngine, never()).paginate(any());
        verify(docxRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));

        ArgumentCaptor<MinutesDocument> documentCaptor = ArgumentCaptor.forClass(MinutesDocument.class);
        verify(minutesDocumentRepository).saveAndFlush(documentCaptor.capture());
        assertThat(documentCaptor.getValue().getMinutesId()).isEqualTo(101L);
        assertThat(documentCaptor.getValue().getFile().getId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("요청 포맷이 없으면 BAD_REQUEST 예외를 던진다")
    void generate_throwsBadRequest_whenFormatIsNull() {
        MinutesDocumentGenerateRequestDto request = MinutesDocumentGenerateRequestDto.builder()
                .sessionId(11L)
                .format(null)
                .build();

        ClientException exception = assertThrows(ClientException.class, () -> service.generate(user, request));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("format is required");
        verify(sessionRepository, never()).findById(anyLong());
    }

    @Test
    @DisplayName("로고 파일이 있으면 바이트와 mimeType을 렌더러로 전달한다")
    void generate_passesLogoBytesToRenderer_whenLogoExists() {
        MinutesDocumentGenerateRequestDto request = MinutesDocumentGenerateRequestDto.builder()
                .sessionId(11L)
                .format(MinutesDocumentFormat.PDF)
                .build();

        MinutesViewSnapshot snapshotWithLogo = MinutesViewSnapshot.builder()
                .sessionId(snapshot.getSessionId())
                .minutesId(snapshot.getMinutesId())
                .title(snapshot.getTitle())
                .meetingAt(snapshot.getMeetingAt())
                .departmentName(snapshot.getDepartmentName())
                .author(snapshot.getAuthor())
                .participants(snapshot.getParticipants())
                .decisions(snapshot.getDecisions())
                .schedules(snapshot.getSchedules())
                .sectionOrders(snapshot.getSectionOrders())
                .logoFileId(333L)
                .logoPosition(snapshot.getLogoPosition())
                .build();

        byte[] logoBytes = "png-bytes".getBytes();
        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();

        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new-file.pdf")
                .sizeBytes(100L)
                .extension("pdf")
                .build();
        storedFile.setId(77L);

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(contextAssembler.assemble(user, 11L)).thenReturn(snapshotWithLogo);
        when(fileStorageService.getFile(333L)).thenReturn(FileDto.builder().id(333L).extension("png").build());
        when(fileStorageService.getFileContent(333L)).thenReturn(new ByteArrayResource(logoBytes));
        when(pdfRenderer.render(eq(snapshotWithLogo), anyList(), eq(logoBytes), eq("image/png"), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new-file.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/new-file.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/new-file.pdf");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.generate(user, request);

        assertThat(result.getFileId()).isEqualTo(77L);
        verify(pdfPaginationEngine).paginate(snapshotWithLogo);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DocumentPageModel>> pageCaptor = ArgumentCaptor.forClass(List.class);
        verify(pdfRenderer).render(eq(snapshotWithLogo), pageCaptor.capture(), eq(logoBytes), eq("image/png"), any(PdfRenderOptions.class));
        assertThat(pageCaptor.getValue()).isEqualTo(pages);
    }

    @Test
    @DisplayName("HWP 생성에도 로고 바이트와 mimeType을 렌더러로 전달한다")
    void generate_passesLogoBytesToHwpRenderer_whenLogoExists() {
        MinutesDocumentGenerateRequestDto request = MinutesDocumentGenerateRequestDto.builder()
                .sessionId(11L)
                .format(MinutesDocumentFormat.HWP)
                .build();

        MinutesViewSnapshot snapshotWithLogo = MinutesViewSnapshot.builder()
                .sessionId(snapshot.getSessionId())
                .minutesId(snapshot.getMinutesId())
                .title(snapshot.getTitle())
                .meetingAt(snapshot.getMeetingAt())
                .departmentName(snapshot.getDepartmentName())
                .author(snapshot.getAuthor())
                .participants(snapshot.getParticipants())
                .decisions(snapshot.getDecisions())
                .schedules(snapshot.getSchedules())
                .sectionOrders(snapshot.getSectionOrders())
                .logoFileId(333L)
                .logoPosition(snapshot.getLogoPosition())
                .build();

        byte[] logoBytes = "png-bytes".getBytes();
        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.hwp")
                .mimeType("application/x-hwp")
                .content("hwp-content".getBytes())
                .build();

        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new-file.hwp")
                .sizeBytes(100L)
                .extension("hwp")
                .build();
        storedFile.setId(77L);

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(contextAssembler.assemble(user, 11L)).thenReturn(snapshotWithLogo);
        when(fileStorageService.getFile(333L)).thenReturn(FileDto.builder().id(333L).extension("png").build());
        when(fileStorageService.getFileContent(333L)).thenReturn(new ByteArrayResource(logoBytes));
        when(hwpRenderer.render(eq(snapshotWithLogo), eq(sectionPlan), eq(logoBytes), eq("image/png"))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new-file.hwp").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/new-file.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/new-file.hwp");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.generate(user, request);

        assertThat(result.getFileId()).isEqualTo(77L);
        verify(pdfPaginationEngine, never()).paginate(snapshotWithLogo);
        verify(hwpRenderer).render(eq(snapshotWithLogo), eq(sectionPlan), eq(logoBytes), eq("image/png"));
    }


    @Test
    @DisplayName("session+format으로 기존 문서를 조회한다")
    void getBySessionAndFormat_returnsExistingDocument() {
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.pdf")
                .sizeBytes(120L)
                .extension("pdf")
                .build();
        storedFile.setId(40L);

        MinutesDocument document = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(101L)
                .format(MinutesDocumentFormat.PDF)
                .file(storedFile)
                .build();
        ReflectionTestUtils.setField(document, "id", 999L);
        ReflectionTestUtils.setField(document, "updatedAt", LocalDateTime.of(2026, 2, 17, 15, 0));

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(minutesDocumentRepository.findAvailableBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(document));
        when(fileLifecycleService.isAvailable(storedFile)).thenReturn(true);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/existing.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/existing.pdf");

        MinutesDocumentResultDto result = service.getBySessionAndFormat(user, 11L, MinutesDocumentFormat.PDF);

        assertThat(result.getId()).isEqualTo(999L);
        assertThat(result.getSessionId()).isEqualTo(11L);
        assertThat(result.getFileId()).isEqualTo(40L);
        assertThat(result.getMediaUrl()).isEqualTo("/media/sessions/11/minutes-documents/existing.pdf");
    }

    @Test
    @DisplayName("session+format 문서 파일이 삭제 상태면 NOT_FOUND 예외를 던진다")
    void getBySessionAndFormat_throwsNotFound_whenDocumentFileIsDeleted() {
        File deletedFile = File.builder()
                .filePath("sessions/11/minutes-documents/deleted.pdf")
                .sizeBytes(120L)
                .extension("pdf")
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedFile.setId(40L);

        MinutesDocument document = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(101L)
                .format(MinutesDocumentFormat.PDF)
                .file(deletedFile)
                .build();
        ReflectionTestUtils.setField(document, "id", 999L);

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(minutesDocumentRepository.findAvailableBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(document));
        when(fileLifecycleService.isAvailable(deletedFile)).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service.getBySessionAndFormat(user, 11L, MinutesDocumentFormat.PDF)
        );

        assertThat(exception.getMessage()).contains("MinutesDocument");
        verify(fileStorageService, never()).getMediaUrl(any());
    }

    @Test
    @DisplayName("조회 포맷이 없으면 BAD_REQUEST 예외를 던진다")
    void getBySessionAndFormat_throwsBadRequest_whenFormatIsNull() {
        ClientException exception = assertThrows(
                ClientException.class,
                () -> service.getBySessionAndFormat(user, 11L, null)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("format is required");
        verify(sessionRepository, never()).findById(anyLong());
    }

    @Test
    @DisplayName("session+format 문서가 없으면 NOT_FOUND 예외를 던진다")
    void getBySessionAndFormat_throwsNotFound_whenNoDocumentExists() {
        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 1L);
        when(minutesDocumentRepository.findAvailableBySessionIdAndFormat(11L, MinutesDocumentFormat.DOCX))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service.getBySessionAndFormat(user, 11L, MinutesDocumentFormat.DOCX)
        );

        assertThat(exception.getMessage()).contains("MinutesDocument");
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 기존 문서가 있으면 생성 없이 반환한다")
    void getOrCreateByMinutesId_returnsExistingWithoutRendering() {
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.pdf")
                .sizeBytes(120L)
                .extension("pdf")
                .build();
        storedFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.PDF)
                .file(storedFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(true);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/existing.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/existing.pdf");

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.PDF);

        assertThat(result.getId()).isEqualTo(999L);
        assertThat(result.getFileId()).isEqualTo(40L);
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(fileStorageService, never()).putFile(any(), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 기존 HWP 문서가 있으면 생성 없이 반환한다")
    void getOrCreateByMinutesId_returnsExistingHwpWithoutRendering() {
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.hwp")
                .sizeBytes(120L)
                .extension("hwp")
                .build();
        storedFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.HWP)
                .file(storedFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(true);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/existing.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/existing.hwp");

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.HWP);

        assertThat(result.getId()).isEqualTo(999L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.HWP);
        assertThat(result.getFileId()).isEqualTo(40L);
        verify(hwpRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(fileStorageService, never()).putFile(any(), any(), any());
    }

    @Test
    @DisplayName("getOrCreateTranscriptSourceByMinutesId: 기존 TXT 전사 원본이 있으면 생성 없이 반환한다")
    void getOrCreateTranscriptSourceByMinutesId_returnsExistingTxtWithoutSttLookup() {
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/transcript.txt")
                .sizeBytes(120L)
                .extension("txt")
                .build();
        storedFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(101L)
                .format(MinutesDocumentFormat.TXT)
                .file(storedFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 1001L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(true);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/transcript.txt"))
                .thenReturn("/media/sessions/11/minutes-documents/transcript.txt");

        MinutesDocumentResultDto result = service.getOrCreateTranscriptSourceByMinutesId(user, 101L);

        assertThat(result.getId()).isEqualTo(1001L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.TXT);
        assertThat(result.getFileId()).isEqualTo(40L);
        verify(sttService, never()).getSessionSttResult(anyLong(), anyLong());
        verify(fileStorageService, never()).putFile(any(), any(), any());
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(hwpRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateTranscriptSourceByMinutesId: 기존 TXT 전사 원본의 minutesId가 다르면 현재 회의록으로 참조를 갱신한다")
    void getOrCreateTranscriptSourceByMinutesId_updatesCurrentMinutesReferenceOnCacheHit() {
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/transcript.txt")
                .sizeBytes(120L)
                .extension("txt")
                .build();
        storedFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.TXT)
                .file(storedFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 1001L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(true);
        when(minutesDocumentRepository.saveAndFlush(existing)).thenReturn(existing);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/transcript.txt"))
                .thenReturn("/media/sessions/11/minutes-documents/transcript.txt");

        MinutesDocumentResultDto result = service.getOrCreateTranscriptSourceByMinutesId(user, 101L);

        assertThat(result.getId()).isEqualTo(1001L);
        assertThat(result.getMinutesId()).isEqualTo(101L);
        assertThat(existing.getMinutesId()).isEqualTo(101L);
        verify(minutesDocumentRepository).saveAndFlush(existing);
        verify(sttService, never()).getSessionSttResult(anyLong(), anyLong());
        verify(fileStorageService, never()).putFile(any(), any(), any());
    }

    @Test
    @DisplayName("getOrCreateTranscriptSourceByMinutesId: 캐시가 없으면 STT fullText를 TXT 파일로 저장한다")
    void getOrCreateTranscriptSourceByMinutesId_createsTxtFromSttFullTextWhenMissing() throws Exception {
        String transcriptText = "SPEAKER_00: 회의를 시작하겠습니다.\nSPEAKER_01: 네.";
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/transcript.txt")
                .sizeBytes((long) transcriptText.getBytes(StandardCharsets.UTF_8).length)
                .extension("txt")
                .build();
        storedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.empty());
        when(sttService.getSessionSttResult(11L, 1L)).thenReturn(SttResultDto.builder()
                .fullText(transcriptText)
                .build());
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/transcript.txt").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/transcript.txt"))
                .thenReturn("/media/sessions/11/minutes-documents/transcript.txt");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.getOrCreateTranscriptSourceByMinutesId(user, 101L);

        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.TXT);
        assertThat(result.getFileId()).isEqualTo(77L);

        ArgumentCaptor<MultipartFile> fileCaptor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(fileStorageService).putFile(eq(null), fileCaptor.capture(), eq("sessions/11/minutes-documents"));
        MultipartFile capturedFile = fileCaptor.getValue();
        assertThat(capturedFile.getOriginalFilename()).isEqualTo("minutes-101-transcript.txt");
        assertThat(capturedFile.getContentType()).isEqualTo("text/plain;charset=UTF-8");
        assertThat(new String(capturedFile.getBytes(), StandardCharsets.UTF_8)).isEqualTo(transcriptText);
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(hwpRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateTranscriptSourceByMinutesId: 기존 TXT 물리 파일이 없으면 같은 슬롯을 재생성한다")
    void getOrCreateTranscriptSourceByMinutesId_repairsMissingPhysicalTxtFile() {
        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/old-transcript.txt")
                .sizeBytes(80L)
                .extension("txt")
                .build();
        oldFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.TXT)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 1001L);

        File repairedFile = File.builder()
                .filePath("sessions/11/minutes-documents/repaired-transcript.txt")
                .sizeBytes(140L)
                .extension("txt")
                .build();
        repairedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(false);
        when(sttService.getSessionSttResult(11L, 1L)).thenReturn(SttResultDto.builder()
                .fullText("다시 생성할 전사 원본")
                .build());
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.TXT))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(40L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/repaired-transcript.txt").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(repairedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/repaired-transcript.txt"))
                .thenReturn("/media/sessions/11/minutes-documents/repaired-transcript.txt");

        MinutesDocumentResultDto result = service.getOrCreateTranscriptSourceByMinutesId(user, 101L);

        assertThat(result.getId()).isEqualTo(1001L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.TXT);
        assertThat(result.getFileId()).isEqualTo(77L);
        verify(fileStorageService).putFile(eq(40L), any(), eq("sessions/11/minutes-documents"));
        verify(sttService).getSessionSttResult(11L, 1L);
    }

    @Test
    @DisplayName("getOrCreateTranscriptSourceByMinutesId: 회사 접근 권한 실패를 전파한다")
    void getOrCreateTranscriptSourceByMinutesId_propagatesCompanyAccessFailure() {
        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doThrow(new ClientException(ErrorCode.UNAUTHORIZED, "User does not have an active membership"))
                .when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);

        ClientException exception = assertThrows(
                ClientException.class,
                () -> service.getOrCreateTranscriptSourceByMinutesId(user, 101L)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
        verify(sttService, never()).getSessionSttResult(anyLong(), anyLong());
        verify(fileStorageService, never()).putFile(any(), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: TXT는 전사 원본 전용 포맷이라 렌더 문서 조회/생성에서 거부한다")
    void getOrCreateByMinutesId_rejectsTxtFormatBeforeRendering() {
        ClientException exception = assertThrows(
                ClientException.class,
                () -> service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.TXT)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Transcript source");
        verify(minutesRepository, never()).findById(anyLong());
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(hwpRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("putByMinutesId: TXT는 전사 원본 전용 포맷이라 렌더 문서 재생성에서 거부한다")
    void putByMinutesId_rejectsTxtFormatBeforeRendering() {
        ClientException exception = assertThrows(
                ClientException.class,
                () -> service.putByMinutesId(user, 101L, MinutesDocumentFormat.TXT)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Transcript source");
        verify(minutesRepository, never()).findById(anyLong());
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
        verify(hwpRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 기존 메타데이터가 있어도 물리 파일이 없으면 요청 포맷만 재생성한다")
    void getOrCreateByMinutesId_repairsMissingPhysicalFileForRequestedFormatOnly() {
        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.pdf")
                .sizeBytes(120L)
                .extension("pdf")
                .build();
        oldFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.PDF)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();
        File repairedFile = File.builder()
                .filePath("sessions/11/minutes-documents/repaired.pdf")
                .sizeBytes(140L)
                .extension("pdf")
                .build();
        repairedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(false);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(40L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/repaired.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(repairedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/repaired.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/repaired.pdf");

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.PDF);

        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.PDF);
        assertThat(result.getFileId()).isEqualTo(77L);
        verify(pdfRenderer).render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class));
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 기존 HWP 메타데이터가 있어도 물리 파일이 없으면 HWP만 재생성한다")
    void getOrCreateByMinutesId_repairsMissingPhysicalHwpForRequestedFormatOnly() {
        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.hwp")
                .sizeBytes(120L)
                .extension("hwp")
                .build();
        oldFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.HWP)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.hwp")
                .mimeType("application/x-hwp")
                .content("hwp-content".getBytes())
                .build();
        File repairedFile = File.builder()
                .filePath("sessions/11/minutes-documents/repaired.hwp")
                .sizeBytes(140L)
                .extension("hwp")
                .build();
        repairedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.existsFileInStorage(40L)).thenReturn(false);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(hwpRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(40L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/repaired.hwp").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(repairedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/repaired.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/repaired.hwp");

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.HWP);

        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.HWP);
        assertThat(result.getFileId()).isEqualTo(77L);
        verify(pdfPaginationEngine, never()).paginate(snapshot);
        verify(hwpRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 문서가 없으면 해당 포맷만 생성한다")
    void getOrCreateByMinutesId_createsRequestedFormatWhenMissing() {
        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new.pdf")
                .sizeBytes(200L)
                .extension("pdf")
                .build();
        storedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/new.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/new.pdf");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.PDF);

        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.PDF);
        verify(pdfPaginationEngine).paginate(snapshot);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DocumentPageModel>> pageCaptor = ArgumentCaptor.forClass(List.class);
        verify(pdfRenderer).render(eq(snapshot), pageCaptor.capture(), eq(null), eq(null), any(PdfRenderOptions.class));
        assertThat(pageCaptor.getValue()).isEqualTo(pages);
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: HWP 문서가 없으면 HWP 포맷만 생성한다")
    void getOrCreateByMinutesId_createsHwpWhenMissing() {
        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.hwp")
                .mimeType("application/x-hwp")
                .content("hwp-content".getBytes())
                .build();
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new.hwp")
                .sizeBytes(200L)
                .extension("hwp")
                .build();
        storedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.empty());
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(hwpRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new.hwp").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/new.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/new.hwp");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.HWP);

        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.HWP);
        verify(pdfPaginationEngine, never()).paginate(snapshot);
        verify(hwpRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));
        verify(pdfRenderer, never()).render(any(), any(), any(), any(), any());
        verify(docxRenderer, never()).render(any(MinutesViewSnapshot.class), any(DocumentSectionPlan.class), any(), any());
    }

    @Test
    @DisplayName("putByMinutesId: 기존 PDF 파일이 있어도 최신 파일로 재생성한다")
    void putByMinutesId_regeneratesPdfEvenWhenStoredFileExists() {
        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.pdf")
                .sizeBytes(120L)
                .extension("pdf")
                .build();
        oldFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.PDF)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("new-pdf-content".getBytes())
                .build();
        File regeneratedFile = File.builder()
                .filePath("sessions/11/minutes-documents/regenerated.pdf")
                .sizeBytes(180L)
                .extension("pdf")
                .build();
        regeneratedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(40L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/regenerated.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(regeneratedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/regenerated.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/regenerated.pdf");

        MinutesDocumentResultDto result = service.putByMinutesId(user, 101L, MinutesDocumentFormat.PDF);

        assertThat(result.getId()).isEqualTo(999L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.PDF);
        assertThat(result.getFileId()).isEqualTo(77L);
        assertThat(result.getMediaUrl()).isEqualTo("/media/sessions/11/minutes-documents/regenerated.pdf");
        verify(pdfRenderer).render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class));
        verify(fileStorageService).putFile(eq(40L), any(), eq("sessions/11/minutes-documents"));
        verify(fileStorageService, never()).existsFileInStorage(anyLong());
    }

    @Test
    @DisplayName("putByMinutesId: 기존 HWP 파일이 있어도 최신 파일로 재생성한다")
    void putByMinutesId_regeneratesHwpEvenWhenStoredFileExists() {
        File oldFile = File.builder()
                .filePath("sessions/11/minutes-documents/existing.hwp")
                .sizeBytes(120L)
                .extension("hwp")
                .build();
        oldFile.setId(40L);
        MinutesDocument existing = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(90L)
                .format(MinutesDocumentFormat.HWP)
                .file(oldFile)
                .build();
        ReflectionTestUtils.setField(existing, "id", 999L);

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.hwp")
                .mimeType("application/x-hwp")
                .content("new-hwp-content".getBytes())
                .build();
        File regeneratedFile = File.builder()
                .filePath("sessions/11/minutes-documents/regenerated.hwp")
                .sizeBytes(180L)
                .extension("hwp")
                .build();
        regeneratedFile.setId(77L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(hwpRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.of(existing));
        when(fileStorageService.putFile(eq(40L), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/regenerated.hwp").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(regeneratedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/regenerated.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/regenerated.hwp");

        MinutesDocumentResultDto result = service.putByMinutesId(user, 101L, MinutesDocumentFormat.HWP);

        assertThat(result.getId()).isEqualTo(999L);
        assertThat(result.getFormat()).isEqualTo(MinutesDocumentFormat.HWP);
        assertThat(result.getFileId()).isEqualTo(77L);
        assertThat(result.getMediaUrl()).isEqualTo("/media/sessions/11/minutes-documents/regenerated.hwp");
        verify(hwpRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));
        verify(fileStorageService).putFile(eq(40L), any(), eq("sessions/11/minutes-documents"));
        verify(fileStorageService, never()).existsFileInStorage(anyLong());
    }

    @Test
    @DisplayName("putAllByMinutesId: PDF, DOCX, HWP를 고정 순서로 모두 생성한다")
    void putAllByMinutesId_generatesPdfDocxAndHwpInOrder() {
        RenderedDocument renderedPdf = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();
        RenderedDocument renderedDocx = RenderedDocument.builder()
                .fileName("minutes-session-11.docx")
                .mimeType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .content("docx-content".getBytes())
                .build();
        RenderedDocument renderedHwp = RenderedDocument.builder()
                .fileName("minutes-session-11.hwp")
                .mimeType("application/x-hwp")
                .content("hwp-content".getBytes())
                .build();
        File storedPdf = File.builder().filePath("sessions/11/minutes-documents/a.pdf").sizeBytes(100L).extension("pdf").build();
        storedPdf.setId(70L);
        File storedDocx = File.builder().filePath("sessions/11/minutes-documents/a.docx").sizeBytes(110L).extension("docx").build();
        storedDocx.setId(71L);
        File storedHwp = File.builder().filePath("sessions/11/minutes-documents/a.hwp").sizeBytes(120L).extension("hwp").build();
        storedHwp.setId(72L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(docxRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(renderedDocx);
        when(hwpRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null))).thenReturn(renderedHwp);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(renderedPdf);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.DOCX))
                .thenReturn(Optional.empty());
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.HWP))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(70L).filePath("sessions/11/minutes-documents/a.pdf").build())
                .thenReturn(FileDto.builder().id(71L).filePath("sessions/11/minutes-documents/a.docx").build())
                .thenReturn(FileDto.builder().id(72L).filePath("sessions/11/minutes-documents/a.hwp").build());
        when(fileLifecycleService.requireAvailableFile(70L, "File")).thenReturn(storedPdf);
        when(fileLifecycleService.requireAvailableFile(71L, "File")).thenReturn(storedDocx);
        when(fileLifecycleService.requireAvailableFile(72L, "File")).thenReturn(storedHwp);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/a.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/a.pdf");
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/a.docx"))
                .thenReturn("/media/sessions/11/minutes-documents/a.docx");
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/a.hwp"))
                .thenReturn("/media/sessions/11/minutes-documents/a.hwp");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        List<MinutesDocumentResultDto> results = service.putAllByMinutesId(user, 101L);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getFormat()).isEqualTo(MinutesDocumentFormat.PDF);
        assertThat(results.get(1).getFormat()).isEqualTo(MinutesDocumentFormat.DOCX);
        assertThat(results.get(2).getFormat()).isEqualTo(MinutesDocumentFormat.HWP);
        verify(pdfPaginationEngine, times(1)).paginate(snapshot);
        verify(paginationEngine, never()).paginate(any());
        verify(pdfRenderer).render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class));
        verify(docxRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));
        verify(hwpRenderer).render(eq(snapshot), eq(sectionPlan), eq(null), eq(null));
    }

    @Test
    @DisplayName("putAllByMinutesId: 한 포맷이라도 실패하면 예외를 전파한다")
    void putAllByMinutesId_propagatesFailure() {
        RenderedDocument renderedPdf = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();
        File storedPdf = File.builder().filePath("sessions/11/minutes-documents/a.pdf").sizeBytes(100L).extension("pdf").build();
        storedPdf.setId(70L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(renderedPdf);
        when(docxRenderer.render(eq(snapshot), eq(sectionPlan), eq(null), eq(null)))
                .thenThrow(new IllegalStateException("docx render failed"));
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(70L).filePath("sessions/11/minutes-documents/a.pdf").build());
        when(fileLifecycleService.requireAvailableFile(70L, "File")).thenReturn(storedPdf);
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/a.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/a.pdf");
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(IllegalStateException.class, () -> service.putAllByMinutesId(user, 101L));
        verify(pdfPaginationEngine, times(1)).paginate(snapshot);
    }

    @Test
    @DisplayName("getOrCreateByMinutesId: 동시 생성 충돌 시 기존 문서를 재조회해 반환한다")
    void getOrCreateByMinutesId_returnsConcurrentDocument_whenInsertRaceOccurs() {
        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-session-11.pdf")
                .mimeType("application/pdf")
                .content("pdf-content".getBytes())
                .build();
        File storedFile = File.builder()
                .filePath("sessions/11/minutes-documents/new.pdf")
                .sizeBytes(200L)
                .extension("pdf")
                .build();
        storedFile.setId(77L);

        File concurrentFile = File.builder()
                .filePath("sessions/11/minutes-documents/concurrent.pdf")
                .sizeBytes(210L)
                .extension("pdf")
                .build();
        concurrentFile.setId(78L);
        MinutesDocument concurrent = MinutesDocument.builder()
                .sessionId(11L)
                .minutesId(101L)
                .format(MinutesDocumentFormat.PDF)
                .file(concurrentFile)
                .build();
        ReflectionTestUtils.setField(concurrent, "id", 2001L);

        when(minutesRepository.findById(101L)).thenReturn(Optional.of(minutes));
        doNothing().when(minutesDocumentAccessValidator).validateCompanyAccess(user, minutes);
        when(minutesDocumentRepository.findBySessionIdAndFormat(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(concurrent));
        when(contextAssembler.assembleFromMinutes(minutes)).thenReturn(snapshot);
        when(pdfRenderer.render(eq(snapshot), anyList(), eq(null), eq(null), any(PdfRenderOptions.class))).thenReturn(rendered);
        when(storagePaths.getMinutesDocumentPath(11L)).thenReturn("sessions/11/minutes-documents");
        when(minutesDocumentRepository.findBySessionIdAndFormatForUpdate(11L, MinutesDocumentFormat.PDF))
                .thenReturn(Optional.empty());
        when(fileStorageService.putFile(eq(null), any(), eq("sessions/11/minutes-documents")))
                .thenReturn(FileDto.builder().id(77L).filePath("sessions/11/minutes-documents/new.pdf").build());
        when(fileLifecycleService.requireAvailableFile(77L, "File")).thenReturn(storedFile);
        when(minutesDocumentRepository.saveAndFlush(any(MinutesDocument.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        when(fileStorageService.getMediaUrl("sessions/11/minutes-documents/concurrent.pdf"))
                .thenReturn("/media/sessions/11/minutes-documents/concurrent.pdf");

        MinutesDocumentResultDto result = service.getOrCreateByMinutesId(user, 101L, MinutesDocumentFormat.PDF);

        assertThat(result.getId()).isEqualTo(2001L);
        assertThat(result.getFileId()).isEqualTo(78L);
        assertThat(result.getMediaUrl()).isEqualTo("/media/sessions/11/minutes-documents/concurrent.pdf");
    }
}
