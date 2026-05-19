package meetings.storage.repository;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.UserRepository;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FileRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private SessionRecordingRepository sessionRecordingRepository;

    @Autowired
    private MinutesDocumentRepository minutesDocumentRepository;

    @Autowired
    private FileRepository fileRepository;

    private Company company;
    private User user;
    private Session session;

    @BeforeEach
    void setUp() {
        company = companyRepository.save(Company.builder()
                .name("Storage Aggregate Company")
                .build());
        user = userRepository.save(User.builder()
                .email("storage-aggregate@example.com")
                .username("storage")
                .password("password")
                .build());
        session = sessionRepository.save(Session.builder()
                .company(company)
                .createdBy(user)
                .build());
    }

    @Test
    @DisplayName("회사 저장량은 사용 가능한 세션 업로드, 스트림 백업, 생성 문서를 모두 합산한다")
    void sumSizeBytesByCompanyId_includesAvailableSessionArtifacts() {
        File uploadedFile = saveFile("sessions/%d/audio.webm".formatted(session.getId()), 100L, FileStatus.AVAILABLE);
        File streamFile = saveFile(
                "sessions/%d/recording-backup/recording-backup.wav".formatted(session.getId()),
                200L,
                FileStatus.AVAILABLE
        );
        File documentFile = saveFile(
                "sessions/%d/minutes-documents/result.pdf".formatted(session.getId()),
                300L,
                FileStatus.AVAILABLE
        );
        saveFile("companies/%d/templates/logo.png".formatted(company.getId()), 400L, FileStatus.AVAILABLE);

        sessionRecordingRepository.save(SessionRecording.builder()
                .session(session)
                .file(uploadedFile)
                .streamFile(streamFile)
                .build());
        minutesDocumentRepository.save(MinutesDocument.builder()
                .sessionId(session.getId())
                .minutesId(1L)
                .format(MinutesDocumentFormat.PDF)
                .file(documentFile)
                .build());

        Long totalSizeBytes = fileRepository.sumSizeBytesByCompanyId(company.getId());

        assertThat(totalSizeBytes).isEqualTo(600L);
    }

    @Test
    @DisplayName("회사 저장량은 삭제된 세션 산출물을 제외한다")
    void sumSizeBytesByCompanyId_excludesDeletedSessionArtifacts() {
        File uploadedFile = saveFile("sessions/%d/audio.webm".formatted(session.getId()), 100L, FileStatus.DELETED);
        File streamFile = saveFile(
                "sessions/%d/recording-backup/recording-backup.wav".formatted(session.getId()),
                200L,
                FileStatus.DELETED
        );
        File documentFile = saveFile(
                "sessions/%d/minutes-documents/result.pdf".formatted(session.getId()),
                300L,
                FileStatus.DELETED
        );

        sessionRecordingRepository.save(SessionRecording.builder()
                .session(session)
                .file(uploadedFile)
                .streamFile(streamFile)
                .build());
        minutesDocumentRepository.save(MinutesDocument.builder()
                .sessionId(session.getId())
                .minutesId(1L)
                .format(MinutesDocumentFormat.PDF)
                .file(documentFile)
                .build());

        Long totalSizeBytes = fileRepository.sumSizeBytesByCompanyId(company.getId());

        assertThat(totalSizeBytes).isZero();
    }

    private File saveFile(String filePath, long sizeBytes, FileStatus status) {
        return fileRepository.save(File.builder()
                .filePath(filePath)
                .sizeBytes(sizeBytes)
                .extension(filePath.substring(filePath.lastIndexOf('.') + 1))
                .status(status)
                .build());
    }
}
