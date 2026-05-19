package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.MinutesRepository;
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
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MinutesServiceDeleteIntegrationTest {

    @Autowired
    private MinutesService minutesService;

    @Autowired
    private MinutesRepository minutesRepository;

    @Autowired
    private MinutesDocumentRepository minutesDocumentRepository;

    @Autowired
    private FileRepository fileRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    private User user;
    private Company company;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
                .email("minutes-delete-it@example.com")
                .username("Minutes Delete User")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build());

        company = companyRepository.save(Company.builder()
                .name("Minutes Delete Company")
                .build());

        membershipRepository.save(Membership.builder()
                .user(user)
                .company(company)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build());
    }

    @Test
    @DisplayName("delete: generated minutes document and file are removed without integrity violation")
    void delete_removesGeneratedDocumentAndFileWithoutIntegrityViolation() {
        Session session = sessionRepository.save(Session.builder()
                .company(company)
                .createdBy(user)
                .status(SessionStatus.COMPLETED)
                .build());

        Minutes minutes = minutesRepository.save(Minutes.builder()
                .session(session)
                .createdBy(user)
                .title("Delete target")
                .summary("summary")
                .meetingAt(LocalDateTime.of(2026, 2, 26, 11, 13))
                .templateName("Template")
                .build());

        File file = fileRepository.save(File.builder()
                .filePath("sessions/%d/minutes-documents/delete-target.pdf".formatted(session.getId()))
                .sizeBytes(123L)
                .extension("pdf")
                .build());

        MinutesDocument document = minutesDocumentRepository.save(MinutesDocument.builder()
                .sessionId(session.getId())
                .minutesId(minutes.getId())
                .format(MinutesDocumentFormat.PDF)
                .file(file)
                .build());

        minutesService.delete(user, minutes.getId());

        assertThat(minutesRepository.findById(minutes.getId())).isEmpty();
        assertThat(minutesDocumentRepository.findById(document.getId())).isEmpty();
        File deletedFile = fileRepository.findById(file.getId()).orElseThrow();
        assertThat(deletedFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(deletedFile.getDeletedAt()).isNotNull();
    }
}
