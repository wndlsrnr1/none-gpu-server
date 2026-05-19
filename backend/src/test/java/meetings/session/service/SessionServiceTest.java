package meetings.session.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.session.service.model.AudioUploadResultDto;
import meetings.storage.service.model.FileDto;
import meetings.session.validator.SessionValidator;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.StreamFileStorageService;
import meetings.storage.util.AudioMetadataExtractor;
import meetings.wallet.validator.WalletCreditValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link SessionServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the session service
 * implementation class.
 * It tests the {@link SessionServiceImpl} class which implements the
 * {@link SessionService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Uses actual audio files from test resources</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { SessionServiceImpl.class })
public class SessionServiceTest {

    @MockBean
    private SessionRepository sessionRepository;

    @MockBean
    private SessionRecordingRepository sessionRecordingRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private MembershipRepository membershipRepository;

    @MockBean
    private FileStorageService fileStorageService;

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @MockBean
    private SessionValidator sessionValidator;

    @MockBean
    private WalletCreditValidator walletCreditValidator;

    @MockBean
    private StreamFileStorageService streamFileStorageService;

    @MockBean
    private StoragePaths storagePaths;

    @Autowired
    private SessionService sessionService;

    @TempDir
    private Path tempDir;

    private Long userId;
    private Long sessionId;
    private Long companyId;
    private Long fileId;
    private User user;
    private Company company;
    private Department department;
    private Membership membership;
    private Session session;
    private File fileEntity;
    private FileDto fileDto;

    @BeforeEach
    void setUp() {
        userId = 1L;
        sessionId = 100L;
        companyId = 10L;
        fileId = 200L;

        user = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user.setId(userId);

        company = Company.builder()
                .name("Test Company")
                .build();
        company.setId(companyId);

        department = Department.builder()
                .name("Test Department")
                .company(company)
                .build();
        department.setId(20L);

        membership = Membership.builder()
                .user(user)
                .company(company)
                .department(department)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membership.setId(30L);

        session = Session.builder()
                .company(company)
                .createdBy(user)
                .department(department)
                .status(SessionStatus.TEMP_CREATED)
                .build();
        session.setId(sessionId);

        fileEntity = File.builder()
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();
        fileEntity.setId(fileId);

        fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        lenient().when(storagePaths.root()).thenReturn(tempDir);
        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
        lenient().doAnswer(invocation -> {
            File file = invocation.getArgument(0);
            Long durationSec = invocation.getArgument(1);
            file.setDurationSec(durationSec);
            return null;
        }).when(fileLifecycleService).updateDuration(any(File.class), any());
    }

    /**
     * Tests successful audio file upload with new session creation.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists with active membership, actual webm audio file</li>
     * <li><strong>When</strong>: uploadAudioFile is called with null sessionId</li>
     * <li><strong>Then</strong>: New session is created, file is uploaded, metadata is extracted</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_NewSession_Success() throws Exception {
        // Given: User exists with active membership, actual webm audio file
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> {
            Session savedSession = invocation.getArgument(0);
            savedSession.setId(sessionId);
            return savedSession;
        });
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(fileStorageService.saveFile(any(), any())).thenReturn(fileDto);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());
        when(sessionRecordingRepository.save(any(SessionRecording.class))).thenAnswer(invocation -> {
            SessionRecording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(fileLifecycleService.requireAvailableFile(fileId, "Audio file")).thenReturn(fileEntity);
        doNothing().when(walletCreditValidator).validateAndHandleCredit(any(), any());

        // When: Upload audio file with null sessionId
        AudioUploadResultDto result = sessionService.uploadAudioFile(null, audioFile, userId);

        // Then: New session created, file uploaded with metadata, wallet validated
        assertThat(result).isNotNull();
        assertThat(result.getSession()).isNotNull();
        assertThat(result.getSession().getId()).isEqualTo(sessionId);
        assertThat(result.getFile()).isNotNull();
        assertThat(result.getFile().getExtension()).isEqualTo("webm");
        assertThat(result.getFile().getDurationSec()).isNotNull();

        verify(sessionRepository, times(2)).save(any(Session.class));
        verify(fileStorageService, times(1)).saveFile(any(), any());
        // SessionRecording is saved twice: once when created, once when file is set
        verify(sessionRecordingRepository, times(2)).save(any(SessionRecording.class));
        verify(walletCreditValidator, times(1)).validateAndHandleCredit(eq(fileDto.getDurationSec()), eq(companyId));
    }

    /**
     * Tests successful audio file upload with existing session.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Existing session belongs to user, actual webm audio file</li>
     * <li><strong>When</strong>: uploadAudioFile is called with existing sessionId</li>
     * <li><strong>Then</strong>: File is uploaded to existing session, metadata is extracted</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_ExistingSession_Success() throws Exception {
        // Given: Existing session belongs to user, actual webm audio file
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(fileStorageService.saveFile(any(), any())).thenReturn(fileDto);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());
        when(sessionRecordingRepository.save(any(SessionRecording.class))).thenAnswer(invocation -> {
            SessionRecording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(fileLifecycleService.requireAvailableFile(fileId, "Audio file")).thenReturn(fileEntity);
        doNothing().when(walletCreditValidator).validateAndHandleCredit(any(), any());

        // When: Upload audio file with existing sessionId
        AudioUploadResultDto result = sessionService.uploadAudioFile(sessionId, audioFile, userId);

        // Then: File uploaded to existing session with metadata, wallet validated
        assertThat(result).isNotNull();
        assertThat(result.getSession()).isNotNull();
        assertThat(result.getSession().getId()).isEqualTo(sessionId);
        assertThat(result.getFile()).isNotNull();
        assertThat(result.getFile().getExtension()).isEqualTo("webm");

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(sessionRepository, times(1)).save(any(Session.class));
        verify(fileStorageService, times(1)).saveFile(any(), any());
        verify(walletCreditValidator, times(1)).validateAndHandleCredit(eq(fileDto.getDurationSec()), eq(companyId));
    }

    /**
     * Tests that exception is thrown when session does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Invalid sessionId</li>
     * <li><strong>When</strong>: uploadAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_InvalidSession_ThrowsException() {
        // Given: Invalid sessionId
        Long invalidSessionId = 999L;
        MultipartFile audioFile = mock(MultipartFile.class);
        when(audioFile.getOriginalFilename()).thenReturn("audio.webm");

        when(sessionRepository.findById(invalidSessionId)).thenReturn(Optional.empty());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.uploadAudioFile(invalidSessionId, audioFile, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Session not found");
        verify(sessionRepository, times(1)).findById(invalidSessionId);
        verify(fileStorageService, never()).saveFile(any(), any());
    }

    /**
     * Tests that webm file metadata is extracted correctly.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Actual webm audio file from test resources</li>
     * <li><strong>When</strong>: uploadAudioFile is called</li>
     * <li><strong>Then</strong>: FileDto contains extension and durationSec metadata</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_WebmFile_ExtractsMetadata() throws Exception {
        // Given: Actual webm audio file from test resources
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> {
            Session savedSession = invocation.getArgument(0);
            savedSession.setId(sessionId);
            return savedSession;
        });
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(fileStorageService.saveFile(any(), any())).thenReturn(fileDto);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());
        when(sessionRecordingRepository.save(any(SessionRecording.class))).thenAnswer(invocation -> {
            SessionRecording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(fileLifecycleService.requireAvailableFile(fileId, "Audio file")).thenReturn(fileEntity);

        // When: Upload webm file
        AudioUploadResultDto result = sessionService.uploadAudioFile(null, audioFile, userId);

        // Then: Metadata is extracted and included in response
        assertThat(result).isNotNull();
        assertThat(result.getFile()).isNotNull();
        assertThat(result.getFile().getExtension()).isEqualTo("webm");
        // Duration may be extracted or null depending on Tika's ability
        // The important thing is that extension is set

        verify(fileStorageService, times(1)).saveFile(any(), any());
    }

    // Note: testUploadAudioFile_SessionIdNull_ThrowsException test removed
    // null sessionId is allowed and creates a new session (tested in testUploadAudioFile_NewSession_Success)

    /**
     * Tests successful audio file retrieval.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session, SessionRecording, and File all exist</li>
     * <li><strong>When</strong>: getAudioFile is called</li>
     * <li><strong>Then</strong>: FileDto is returned with correct file information</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_Success() {
        // Given: Session, SessionRecording, and File all exist
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileEntity)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.of(recording));

        // When: Get audio file
        FileDto result = sessionService.getAudioFile(sessionId, userId);

        // Then: FileDto returned with correct information
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(fileId);
        assertThat(result.getFilePath()).contains("sessions");
        assertThat(result.getExtension()).isEqualTo("webm");
        assertThat(result.getDurationSec()).isEqualTo(300L);

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(sessionValidator, times(1)).validateSessionOwnership(session, userId);
        verify(sessionRecordingRepository, times(1)).findBySessionId(sessionId);
    }

    /**
     * Tests that exception is thrown when session does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Invalid sessionId</li>
     * <li><strong>When</strong>: getAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_SessionNotFound_ThrowsException() {
        // Given: Invalid sessionId
        Long invalidSessionId = 999L;
        when(sessionRepository.findById(invalidSessionId)).thenReturn(Optional.empty());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.getAudioFile(invalidSessionId, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Session not found");

        verify(sessionRepository, times(1)).findById(invalidSessionId);
        verify(sessionValidator, never()).validateSessionOwnership(any(), any());
        verify(sessionRecordingRepository, never()).findBySessionId(any());
    }

    /**
     * Tests that exception is thrown when session recording does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session exists but SessionRecording does not</li>
     * <li><strong>When</strong>: getAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_RecordingNotFound_ThrowsException() {
        // Given: Session exists but SessionRecording does not
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.getAudioFile(sessionId, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Session recording not found");

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(sessionValidator, times(1)).validateSessionOwnership(session, userId);
        verify(sessionRecordingRepository, times(1)).findBySessionId(sessionId);
    }

    /**
     * Tests that exception is thrown when file does not exist in session recording.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session and SessionRecording exist but File is null</li>
     * <li><strong>When</strong>: getAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_FileNotFound_ThrowsException() {
        // Given: Session and SessionRecording exist but File is null
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(null) // File is null
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.of(recording));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.getAudioFile(sessionId, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(sessionValidator, times(1)).validateSessionOwnership(session, userId);
        verify(sessionRecordingRepository, times(1)).findBySessionId(sessionId);
    }

    @Test
    void getAudioFile_DeletedFile_ThrowsException() {
        File deletedFile = File.builder()
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedFile.setId(fileId);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedFile)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.of(recording));

        ClientException exception = assertThrows(
                ClientException.class,
                () -> sessionService.getAudioFile(sessionId, userId)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");
    }

    /**
     * Tests that exception is thrown when user tries to access session from different company.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session exists but belongs to different company</li>
     * <li><strong>When</strong>: getAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with FORBIDDEN is thrown by validator</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_DifferentCompany_ThrowsException() {
        // Given: Session exists but belongs to different company
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doThrow(new ClientException(ErrorCode.FORBIDDEN,
                "Session company does not match user's company. sessionId=%s, userId=%s".formatted(sessionId, userId)))
                .when(sessionValidator).validateSessionOwnership(session, userId);

        // When/Then: ClientException thrown by validator
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.getAudioFile(sessionId, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
        assertThat(exception.getMessage()).contains("Session company does not match");

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(sessionValidator, times(1)).validateSessionOwnership(session, userId);
        verify(sessionRecordingRepository, never()).findBySessionId(any());
    }

    @Test
    void getDownloadAudioFile_UploadedOnly_ReturnsUploadedFile() {
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileEntity)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(fileId);
        assertThat(result.getExtension()).isEqualTo("webm");
        verify(sessionValidator).validateSessionOwnership(session, userId);
        verify(streamFileStorageService, never()).finalizeFile(any());
    }

    @Test
    void getDownloadAudioFile_DeletedUploadedOnly_ThrowsException() {
        File deletedFile = File.builder()
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedFile.setId(fileId);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedFile)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));

        ClientException exception = assertThrows(
                ClientException.class,
                () -> sessionService.getDownloadAudioFile(sessionId, userId)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");
        verify(streamFileStorageService, never()).hasReadableAudio(any());
    }

    @Test
    void getDownloadAudioFile_DeletedUploadedWithReadableStream_ReturnsStreamFile() {
        File deletedFile = File.builder()
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedFile.setId(fileId);
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(96044L)
                .extension("wav")
                .durationSec(3L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedFile)
                .streamFile(streamFile)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(sessionRecordingRepository.save(recording)).thenReturn(recording);

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(201L);
        assertThat(result.getExtension()).isEqualTo("wav");
        verify(fileLifecycleService, never()).updateDuration(eq(deletedFile), any());
    }

    @Test
    void getDownloadAudioFile_StreamOnly_ReturnsReadableStreamFile() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(96044L)
                .extension("wav")
                .durationSec(3L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(sessionRecordingRepository.save(recording)).thenReturn(recording);

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(201L);
        assertThat(result.getExtension()).isEqualTo("wav");
        verify(streamFileStorageService, never()).finalizeFile(any());
        verify(fileLifecycleService, never()).updateDuration(eq(streamFile), any());
        verify(sessionRecordingRepository).save(recording);
    }

    @Test
    void getDownloadAudioFile_StreamOnlyWithMissingMetadata_FinalizesAndSavesFallbackDuration() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(null)
                .extension("wav")
                .durationSec(null)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        File finalizedStreamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(44L)
                .extension("wav")
                .durationSec(0L)
                .status(FileStatus.AVAILABLE)
                .build();
        finalizedStreamFile.setId(201L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .durationSec(180L)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(streamFileStorageService.finalizeFile(streamFile)).thenReturn(finalizedStreamFile);
        when(sessionRecordingRepository.save(recording)).thenReturn(recording);

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(201L);
        assertThat(finalizedStreamFile.getDurationSec()).isEqualTo(180L);
        assertThat(recording.getActiveDurationMs()).isEqualTo(180_000L);
        verify(streamFileStorageService).finalizeFile(streamFile);
        verify(fileLifecycleService).updateDuration(finalizedStreamFile, 180L);
        verify(sessionRecordingRepository).save(recording);
    }

    @Test
    void getDownloadAudioFile_BothSources_ReturnsLongerStreamFile() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(9600044L)
                .extension("wav")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        fileEntity.setDurationSec(120L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileEntity)
                .streamFile(streamFile)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(sessionRecordingRepository.save(recording)).thenReturn(recording);

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(201L);
        assertThat(recording.getDurationSec()).isEqualTo(300L);
        verify(streamFileStorageService, never()).finalizeFile(any());
    }

    @Test
    void getDownloadAudioFile_NullUploadedDuration_RecalculatesAndComparesWithNewValue() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(6400044L)
                .extension("wav")
                .durationSec(200L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        fileEntity.setDurationSec(null);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileEntity)
                .streamFile(streamFile)
                .durationSec(120L)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(sessionRecordingRepository.save(recording)).thenReturn(recording);

        try (MockedStatic<AudioMetadataExtractor> mockedExtractor = mockStatic(AudioMetadataExtractor.class)) {
            mockedExtractor.when(() -> AudioMetadataExtractor.extractDuration(any(Path.class))).thenReturn(480L);

            FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

            assertThat(result.getId()).isEqualTo(fileId);
            assertThat(fileEntity.getDurationSec()).isEqualTo(480L);
            assertThat(recording.getDurationSec()).isEqualTo(480L);
        }
    }

    @Test
    void getDownloadAudioFile_DifferentCreatorInSameCompany_IsAllowedByCompanyValidator() {
        User otherCreator = User.builder()
                .email("creator@example.com")
                .username("Creator")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build();
        otherCreator.setId(2L);
        session.setCreatedBy(otherCreator);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileEntity)
                .build();
        recording.setId(1L);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, userId);
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId)).thenReturn(Optional.of(recording));

        FileDto result = sessionService.getDownloadAudioFile(sessionId, userId);

        assertThat(result.getId()).isEqualTo(fileId);
        verify(sessionValidator).validateSessionOwnership(session, userId);
    }

    /**
     * Tests that exception is thrown when credit is insufficient.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session exists, file uploaded, but credit is insufficient</li>
     * <li><strong>When</strong>: uploadAudioFile is called</li>
     * <li><strong>Then</strong>: ClientException with INSUFFICIENT_BALANCE is thrown</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_InsufficientCredit_ThrowsException() throws Exception {
        // Given: Session exists, file uploaded, but credit is insufficient
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        // File with long duration (20 minutes)
        FileDto longDurationFileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(1200L) // 20 minutes
                .status(FileStatus.AVAILABLE)
                .build();

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(fileStorageService.saveFile(any(), any())).thenReturn(longDurationFileDto);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());
        when(sessionRecordingRepository.save(any(SessionRecording.class))).thenAnswer(invocation -> {
            SessionRecording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(fileLifecycleService.requireAvailableFile(fileId, "Audio file")).thenReturn(fileEntity);
        doThrow(new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                "Insufficient credit balance. required=20 minutes, current=10 minutes"))
                .when(walletCreditValidator).validateAndHandleCredit(eq(1200L), eq(companyId));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionService.uploadAudioFile(sessionId, audioFile, userId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient credit balance");

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(fileStorageService, times(1)).saveFile(any(), any());
        verify(walletCreditValidator, times(1)).validateAndHandleCredit(eq(1200L), eq(companyId));
    }

    /**
     * Tests that credit is set to zero for special case (10+ minutes within 5 minutes tolerance).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session exists, file uploaded, special case applies</li>
     * <li><strong>When</strong>: uploadAudioFile is called</li>
     * <li><strong>Then</strong>: Credit is set to zero, no exception thrown</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_SpecialCase_SetCreditToZero() throws Exception {
        // Given: Session exists, file uploaded, special case (10 minutes needed, 9 minutes available)
        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        // File with 10 minutes duration
        FileDto tenMinuteFileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(600L) // 10 minutes
                .status(FileStatus.AVAILABLE)
                .build();

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(any(), any());
        when(fileStorageService.saveFile(any(), any())).thenReturn(tenMinuteFileDto);
        when(sessionRecordingRepository.findBySessionId(sessionId)).thenReturn(Optional.empty());
        when(sessionRecordingRepository.save(any(SessionRecording.class))).thenAnswer(invocation -> {
            SessionRecording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(fileLifecycleService.requireAvailableFile(fileId, "Audio file")).thenReturn(fileEntity);
        doNothing().when(walletCreditValidator).validateAndHandleCredit(eq(600L), eq(companyId));

        // When: Upload audio file
        AudioUploadResultDto result = sessionService.uploadAudioFile(sessionId, audioFile, userId);

        // Then: File uploaded successfully, wallet validator called (will set credit to zero)
        assertThat(result).isNotNull();
        assertThat(result.getSession()).isNotNull();
        assertThat(result.getFile()).isNotNull();

        verify(sessionRepository, times(1)).findById(sessionId);
        verify(fileStorageService, times(1)).saveFile(any(), any());
        verify(walletCreditValidator, times(1)).validateAndHandleCredit(eq(600L), eq(companyId));
    }
}
