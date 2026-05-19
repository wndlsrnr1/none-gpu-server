package meetings.stt.repository;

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
import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRepository;
import meetings.stt.entity.SessionStt;
import meetings.stt.entity.SttSegment;
import meetings.stt.entity.SttSpeaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test class for SessionSttRepository.
 * 
 * <p>
 * This test class contains integration tests for SessionSttRepository that test
 * JPA repository operations and cascade delete behavior.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real database (H2 in-memory for testing)</li>
 * <li>Tests repository query methods</li>
 * <li>Tests cascade delete behavior</li>
 * <li>Tests EntityGraph eager loading</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @SpringBootTest}: Loads full application context</li>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @Transactional}: Rolls back after each test</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class SessionSttRepositoryTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private SessionSttRepository sessionSttRepository;

    @Autowired
    private SttSegmentRepository sttSegmentRepository;

    @Autowired
    private SttSpeakerRepository sttSpeakerRepository;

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

    private Session session;
    private SessionStt sessionStt;

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Creates test entities in database.
     */
    @BeforeEach
    public void setUp() {
        // Create user
        User user = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user = userRepository.save(user);

        // Create company
        Company company = Company.builder()
                .name("Test Company")
                .build();
        company = companyRepository.save(company);

        // Create department
        Department department = Department.builder()
                .name("Test Department")
                .company(company)
                .build();
        department = departmentRepository.save(department);

        // Create membership
        Membership membership = Membership.builder()
                .user(user)
                .company(company)
                .department(department)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membership = membershipRepository.save(membership);

        // Create session
        session = Session.builder()
                .company(company)
                .createdBy(user)
                .department(department)
                .status(SessionStatus.UPLOAD_COMPLETED)
                .build();
        session = sessionRepository.save(session);

        // Create SessionStt
        sessionStt = SessionStt.builder()
                .session(session)
                .fullText("Test transcription text")
                .language("ko")
                .duration(300.0)
                .build();
        sessionStt = sessionSttRepository.save(sessionStt);
    }

    /**
     * Tests that findBySessionId returns SessionStt when it exists.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: SessionStt exists for session</li>
     * <li><strong>When</strong>: Call findBySessionId(sessionId)</li>
     * <li><strong>Then</strong>: Verify SessionStt is returned</li>
     * </ol>
     */
    @Test
    void testFindBySessionId() {
        // Given: SessionStt exists (setUp)

        // When: Find by session ID
        Optional<SessionStt> result = sessionSttRepository.findBySessionId(session.getId());

        // Then: Verify SessionStt is returned
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(sessionStt.getId());
        assertThat(result.get().getSession().getId()).isEqualTo(session.getId());
        assertThat(result.get().getFullText()).isEqualTo("Test transcription text");
    }

    /**
     * Tests that findWithSegmentsAndSpeakersBySessionId eagerly loads segments and speakers.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: SessionStt with segments and speakers exists</li>
     * <li><strong>When</strong>: Call findWithSegmentsAndSpeakersBySessionId(sessionId)</li>
     * <li><strong>Then</strong>: Verify SessionStt with segments and speakers is returned</li>
     * </ol>
     */
    @Test
    void testFindWithSegmentsAndSpeakersBySessionId() {
        // Given: SessionStt with segments and speakers
        SttSegment segment = SttSegment.builder()
                .sessionStt(sessionStt)
                .segmentId(0)
                .start(0.0)
                .end(5.0)
                .text("Test segment")
                .speaker("Speaker 1")
                .build();
        sttSegmentRepository.save(segment);

        SttSpeaker speaker = SttSpeaker.builder()
                .sessionStt(sessionStt)
                .speakerId("Speaker 1")
                .totalTime(100.0)
                .segmentCount(10)
                .wordCount(50)
                .build();
        sttSpeakerRepository.save(speaker);

        entityManager.flush();
        entityManager.clear();

        // When: Find with segments and speakers
        Optional<SessionStt> result = sessionSttRepository
                .findWithSegmentsAndSpeakersBySessionId(session.getId());

        // Then: Verify SessionStt with segments and speakers is returned
        assertThat(result).isPresent();
        SessionStt found = result.get();
        assertThat(found.getSegments()).hasSize(1);
        assertThat(found.getSpeakers()).hasSize(1);
        assertThat(found.getSegments().get(0).getText()).isEqualTo("Test segment");
        assertThat(found.getSpeakers().get(0).getSpeakerId()).isEqualTo("Speaker 1");
    }

    /**
     * Tests that deleting SessionStt cascades to segments and speakers.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: SessionStt with segments and speakers exists</li>
     * <li><strong>When</strong>: Delete SessionStt</li>
     * <li><strong>Then</strong>: Verify segments and speakers are also deleted</li>
     * </ol>
     */
    @Test
    void testCascadeDelete() {
        // Given: SessionStt with segments and speakers
        SttSegment segment = SttSegment.builder()
                .sessionStt(sessionStt)
                .segmentId(0)
                .start(0.0)
                .end(5.0)
                .text("Test segment")
                .speaker("Speaker 1")
                .build();
        sttSegmentRepository.save(segment);

        SttSpeaker speaker = SttSpeaker.builder()
                .sessionStt(sessionStt)
                .speakerId("Speaker 1")
                .totalTime(100.0)
                .segmentCount(10)
                .wordCount(50)
                .build();
        sttSpeakerRepository.save(speaker);

        Long segmentId = segment.getId();
        Long speakerId = speaker.getId();

        entityManager.flush();
        entityManager.clear();

        SessionStt persistedSessionStt = sessionSttRepository.findById(sessionStt.getId())
                .orElseThrow();

        // When: Delete SessionStt
        sessionSttRepository.delete(persistedSessionStt);
        entityManager.flush();
        entityManager.clear();

        // Then: Verify segments and speakers are also deleted
        assertThat(sttSegmentRepository.findById(segmentId)).isEmpty();
        assertThat(sttSpeakerRepository.findById(speakerId)).isEmpty();
    }

    /**
     * Tests that findBySessionId returns empty when SessionStt does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session exists but no SessionStt</li>
     * <li><strong>When</strong>: Call findBySessionId(sessionId)</li>
     * <li><strong>Then</strong>: Verify empty Optional is returned</li>
     * </ol>
     */
    @Test
    void testFindBySessionId_NotFound() {
        // Given: Session without SessionStt
        Session newSession = Session.builder()
                .company(session.getCompany())
                .createdBy(session.getCreatedBy())
                .department(session.getDepartment())
                .status(SessionStatus.TEMP_CREATED)
                .build();
        newSession = sessionRepository.save(newSession);

        // When: Find by session ID
        Optional<SessionStt> result = sessionSttRepository.findBySessionId(newSession.getId());

        // Then: Verify empty Optional is returned
        assertThat(result).isEmpty();
    }
}
