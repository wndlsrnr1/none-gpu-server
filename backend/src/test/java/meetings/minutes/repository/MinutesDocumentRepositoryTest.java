package meetings.minutes.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MinutesDocumentRepositoryTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private MinutesDocumentRepository minutesDocumentRepository;

    @Autowired
    private MinutesRepository minutesRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private FileRepository fileRepository;

    private Session session;
    private Minutes minutes;
    private File file;

    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("minutes-doc-test@example.com")
                .username("Minutes Doc Test")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user = userRepository.save(user);

        Company company = Company.builder()
                .name("Minutes Doc Company")
                .build();
        company = companyRepository.save(company);

        Department department = Department.builder()
                .name("Minutes Doc Department")
                .company(company)
                .build();
        department = departmentRepository.save(department);

        Membership membership = Membership.builder()
                .user(user)
                .company(company)
                .department(department)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membershipRepository.save(membership);

        session = Session.builder()
                .company(company)
                .createdBy(user)
                .department(department)
                .status(SessionStatus.COMPLETED)
                .build();
        session = sessionRepository.save(session);

        minutes = Minutes.builder()
                .session(session)
                .createdBy(user)
                .title("테스트 회의록")
                .summary("요약")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 10, 0))
                .templateName("템플릿")
                .build();
        minutes = minutesRepository.save(minutes);

        file = File.builder()
                .filePath("sessions/%d/minutes-documents/test.pdf".formatted(session.getId()))
                .sizeBytes(1234L)
                .extension("pdf")
                .build();
        file = fileRepository.save(file);
    }

    @Test
    @DisplayName("sessionId + format으로 minutes 문서를 조회한다")
    void findBySessionIdAndFormat_returnsDocument() {
        MinutesDocument saved = minutesDocumentRepository.save(
                MinutesDocument.builder()
                        .sessionId(session.getId())
                        .minutesId(minutes.getId())
                        .format(MinutesDocumentFormat.PDF)
                        .file(file)
                        .build()
        );

        Optional<MinutesDocument> found = minutesDocumentRepository
                .findBySessionIdAndFormat(session.getId(), MinutesDocumentFormat.PDF);

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getFile().getId()).isEqualTo(file.getId());
    }

    @Test
    @DisplayName("sessionId + format 조회에서 사용 가능한 파일만 반환한다")
    void findAvailableBySessionIdAndFormat_returnsOnlyAvailableFileDocument() {
        MinutesDocument availableDocument = saveDocument(MinutesDocumentFormat.PDF, 100L, FileStatus.AVAILABLE);
        saveDocument(MinutesDocumentFormat.DOCX, 200L, FileStatus.DELETED);

        Optional<MinutesDocument> available = minutesDocumentRepository.findAvailableBySessionIdAndFormat(
                session.getId(),
                MinutesDocumentFormat.PDF
        );
        Optional<MinutesDocument> deleted = minutesDocumentRepository.findAvailableBySessionIdAndFormat(
                session.getId(),
                MinutesDocumentFormat.DOCX
        );

        assertThat(available).isPresent();
        assertThat(available.get().getId()).isEqualTo(availableDocument.getId());
        assertThat(deleted).isEmpty();
    }

    @Test
    @DisplayName("sessionId + format 조합은 유일해야 한다")
    void uniqueConstraint_blocksDuplicateSessionFormat() {
        minutesDocumentRepository.save(
                MinutesDocument.builder()
                        .sessionId(session.getId())
                        .minutesId(minutes.getId())
                        .format(MinutesDocumentFormat.DOCX)
                        .file(file)
                        .build()
        );

        File anotherFile = fileRepository.save(File.builder()
                .filePath("sessions/%d/minutes-documents/test2.docx".formatted(session.getId()))
                .sizeBytes(555L)
                .extension("docx")
                .build());

        assertThrows(DataIntegrityViolationException.class, () -> {
            minutesDocumentRepository.save(
                    MinutesDocument.builder()
                            .sessionId(session.getId())
                            .minutesId(minutes.getId())
                            .format(MinutesDocumentFormat.DOCX)
                            .file(anotherFile)
                            .build()
            );
            entityManager.flush();
            entityManager.clear();
        });
    }

    @Test
    @DisplayName("sessionId 목록 기준으로 사용 가능한 문서 파일 용량을 합산한다")
    void sumAvailableSizeBytesBySessionIds_returnsDocumentCacheSizeBySession() {
        saveDocument(MinutesDocumentFormat.PDF, 100L, FileStatus.AVAILABLE);
        saveDocument(MinutesDocumentFormat.DOCX, 200L, FileStatus.AVAILABLE);
        saveDocument(MinutesDocumentFormat.HWP, 300L, FileStatus.AVAILABLE);
        saveDocument(MinutesDocumentFormat.TXT, 400L, FileStatus.AVAILABLE);

        List<MinutesDocumentRepository.SessionDocumentSizeProjection> results =
                minutesDocumentRepository.sumAvailableSizeBytesBySessionIds(List.of(session.getId()));

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getSessionId()).isEqualTo(session.getId());
        assertThat(results.get(0).getSizeBytes()).isEqualTo(1000L);
    }

    @Test
    @DisplayName("삭제된 파일은 문서 캐시 용량 합산에서 제외한다")
    void sumAvailableSizeBytesBySessionIds_excludesDeletedFiles() {
        saveDocument(MinutesDocumentFormat.PDF, 100L, FileStatus.AVAILABLE);
        saveDocument(MinutesDocumentFormat.DOCX, 200L, FileStatus.DELETED);

        Map<Long, Long> sizeBySessionId = minutesDocumentRepository
                .sumAvailableSizeBytesBySessionIds(List.of(session.getId()))
                .stream()
                .collect(Collectors.toMap(
                        MinutesDocumentRepository.SessionDocumentSizeProjection::getSessionId,
                        MinutesDocumentRepository.SessionDocumentSizeProjection::getSizeBytes
                ));

        assertThat(sizeBySessionId).containsEntry(session.getId(), 100L);
    }

    private MinutesDocument saveDocument(MinutesDocumentFormat format, long sizeBytes, FileStatus status) {
        File documentFile = File.builder()
                .filePath("sessions/%d/minutes-documents/test-%s.%s".formatted(
                        session.getId(),
                        format.name().toLowerCase(),
                        format.getExtension()
                ))
                .sizeBytes(sizeBytes)
                .extension(format.getExtension())
                .status(status)
                .build();
        documentFile = fileRepository.save(documentFile);

        return minutesDocumentRepository.save(MinutesDocument.builder()
                .sessionId(session.getId())
                .minutesId(minutes.getId())
                .format(format)
                .file(documentFile)
                .build());
    }
}
