package meetings.stt.service;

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
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.stt.client.SttClient;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import meetings.stt.entity.SessionStt;
import meetings.stt.entity.SttSegment;
import meetings.stt.entity.SttSpeaker;
import meetings.stt.repository.SessionSttRepository;
import meetings.stt.repository.SttSegmentRepository;
import meetings.stt.repository.SttSpeakerRepository;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.stt.service.model.SttSpeakerDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Integration test class for SttService.
 * 
 * <p>
 * This test class contains integration tests for SttService that test the
 * complete
 * flow from session audio retrieval to STT conversion and database persistence.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real database (H2 in-memory for testing)</li>
 * <li>Uses real repositories and services</li>
 * <li>Tests complete flow: Session → File → STT → DB storage</li>
 * <li>Validates repository data after STT conversion</li>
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
public class SttServiceTest {

        @Autowired
        private SttService sttService;

        @MockBean
        private SttClient sttClient;

        @Autowired
        private SessionRepository sessionRepository;

        @Autowired
        private SessionRecordingRepository sessionRecordingRepository;

        @Autowired
        private SessionSttRepository sessionSttRepository;

        @Autowired
        private SttSegmentRepository sttSegmentRepository;

        @Autowired
        private SttSpeakerRepository sttSpeakerRepository;

        @Autowired
        private FileRepository fileRepository;

        @Autowired
        private FileStorageService fileStorageService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private MembershipRepository membershipRepository;

        @Autowired
        private CompanyRepository companyRepository;

        @Autowired
        private DepartmentRepository departmentRepository;

        private Long userId;
        private Long sessionId;
        private Long fileId;
        private User user;
        private Company company;
        private Department department;
        private Membership membership;
        private Session session;
        private SessionRecording recording;
        private File audioFile;
        private SttResultDto mockedSttResult;

        /**
         * Prepares common data used by all test methods.
         * 
         * <p>
         * This method is automatically called before each test method.
         * Creates test entities in database.
         */
        @BeforeEach
        public void setUp() throws Exception {
                userId = null;
                sessionId = 100L;
                fileId = 200L;

                // Create user
                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user = userRepository.save(user);
                userId = user.getId();

                // Create company
                company = Company.builder()
                                .name("Test Company")
                                .build();
                company = companyRepository.save(company);

                // Create department
                department = Department.builder()
                                .name("Test Department")
                                .company(company)
                                .build();
                department = departmentRepository.save(department);

                // Create membership
                membership = Membership.builder()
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
                sessionId = session.getId();

                // Create and save audio file
                ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
                String filePath = "sessions/%d/audio.webm".formatted(sessionId);
                FileDto fileDto = fileStorageService.saveFile(
                                new MockMultipartFile("audio", "test-audio.webm", "audio/webm",
                                                resource.getInputStream().readAllBytes()),
                                filePath);
                fileId = fileDto.getId();

                audioFile = fileRepository.findById(fileId)
                                .orElseThrow(() -> new RuntimeException("File not found"));

                // Create session recording
                recording = SessionRecording.builder()
                                .session(session)
                                .file(audioFile)
                                .build();
                recording = sessionRecordingRepository.save(recording);

                mockedSttResult = SttResultDto.builder()
                                .fullText("Mock transcription text")
                                .language("ko")
                                .duration(301.0)
                                .segments(List.of(
                                                SttSegmentDto.builder()
                                                                .id(0)
                                                                .start(0.0)
                                                                .end(5.0)
                                                                .text("First segment text")
                                                                .speaker("Speaker 1")
                                                                .build(),
                                                SttSegmentDto.builder()
                                                                .id(1)
                                                                .start(5.0)
                                                                .end(10.0)
                                                                .text("Second segment text")
                                                                .speaker("Speaker 2")
                                                                .build()))
                                .speakers(List.of(
                                                SttSpeakerDto.builder()
                                                                .speakerId("Speaker 1")
                                                                .totalTime(100.0)
                                                                .segmentCount(1)
                                                                .wordCount(10)
                                                                .build(),
                                                SttSpeakerDto.builder()
                                                                .speakerId("Speaker 2")
                                                                .totalTime(201.0)
                                                                .segmentCount(1)
                                                                .wordCount(20)
                                                                .build()))
                                .build();

                when(sttClient.convertAudio(any(Resource.class), eq("ko"))).thenReturn(mockedSttResult);
        }

        /**
         * Tests that convertSessionAudio successfully converts audio and saves to
         * database.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Session with audio file exists</li>
         * <li><strong>When</strong>: Call convertSessionAudio(sessionId)</li>
         * <li><strong>Then</strong>: Verify SessionStt, SttSegment, SttSpeaker are
         * saved to database</li>
         * </ol>
         * 
         * <p>
         * Validation items:
         * <ul>
         * <li>SttResultDto is returned</li>
         * <li>SessionStt entity is saved in database</li>
         * <li>SttSegment entities are saved in database</li>
         * <li>SttSpeaker entities are saved in database</li>
         * <li>Repository queries return correct data</li>
         * </ul>
         * 
         * <p>
         * Note: STT client is mocked to make this test deterministic.
         */
        @Test
        void testConvertSessionAudio_Success() {
                // Given: Session with audio file exists (setUp)

                // When: Convert session audio
                SttResultDto result = sttService.convertSessionAudio(sessionId, userId);

                // Then: Verify result
                assertThat(result).isNotNull();
                 assertThat(result.getFullText()).isEqualTo(mockedSttResult.getFullText());
                 assertThat(result.getSegments()).hasSize(mockedSttResult.getSegments().size());
                 assertThat(result.getSpeakers()).hasSize(mockedSttResult.getSpeakers().size());

                // Verify SessionStt is saved in database
                Optional<SessionStt> sessionSttOpt = sessionSttRepository.findBySessionId(sessionId);
                assertThat(sessionSttOpt).isPresent();

                SessionStt sessionStt = sessionSttOpt.get();
                assertThat(sessionStt.getSession().getId()).isEqualTo(sessionId);
                assertThat(sessionStt.getFullText()).isEqualTo(result.getFullText());
                assertThat(sessionStt.getLanguage()).isEqualTo(result.getLanguage());
                assertThat(sessionStt.getDuration()).isEqualTo(result.getDuration());

                // Verify SttSegments are saved
                List<SttSegment> segments = sttSegmentRepository.findBySessionSttId(sessionStt.getId());
                assertThat(segments).hasSize(result.getSegments().size());
                segments.forEach(segment -> {
                        assertThat(segment.getSessionStt().getId()).isEqualTo(sessionStt.getId());
                        assertThat(segment.getText()).isNotEmpty();
                });

                // Verify SttSpeakers are saved
                List<SttSpeaker> speakers = sttSpeakerRepository.findBySessionSttId(sessionStt.getId());
                assertThat(speakers).hasSize(result.getSpeakers().size());
                speakers.forEach(speaker -> {
                        assertThat(speaker.getSessionStt().getId()).isEqualTo(sessionStt.getId());
                        assertThat(speaker.getSpeakerId()).isNotEmpty();
                });
        }

        @Test
        void testConvertSessionAudio_AllowsSameCompanyMember() {
                User sameCompanyUser = createActiveMember("same-company@example.com", company);

                SttResultDto result = sttService.convertSessionAudio(sessionId, sameCompanyUser.getId());

                assertThat(result).isNotNull();
                assertThat(result.getFullText()).isEqualTo(mockedSttResult.getFullText());
        }

        @Test
        void testConvertSessionAudio_RejectsDifferentCompanyBeforeSttCall() {
                Company otherCompany = companyRepository.save(Company.builder()
                                .name("Other Company")
                                .build());
                User otherCompanyUser = createActiveMember("other-company@example.com", otherCompany);

                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.convertSessionAudio(sessionId, otherCompanyUser.getId()));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                verify(sttClient, never()).convertAudio(any(Resource.class), eq("ko"));
        }

        /**
         * Tests that convertSessionAudio updates existing SessionStt when it already
         * exists.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: SessionStt already exists for the session</li>
         * <li><strong>When</strong>: Call convertSessionAudio(sessionId)</li>
         * <li><strong>Then</strong>: Verify existing SessionStt is updated, old
         * segments/speakers are replaced</li>
         * </ol>
         */
        @Test
        void testConvertSessionAudio_UpdateExistingStt() {
                // Given: Existing SessionStt with segments and speakers
                SessionStt existingStt = SessionStt.builder()
                                .session(session)
                                .fullText("Old text")
                                .language("en")
                                .duration(100.0)
                                .build();
                existingStt = sessionSttRepository.save(existingStt);

                SttSegment oldSegment = SttSegment.builder()
                                .sessionStt(existingStt)
                                .segmentId(0)
                                .start(0.0)
                                .end(5.0)
                                .text("Old segment")
                                .speaker("Old Speaker")
                                .build();
                sttSegmentRepository.save(oldSegment);

                SttSpeaker oldSpeaker = SttSpeaker.builder()
                                .sessionStt(existingStt)
                                .speakerId("Old Speaker")
                                .totalTime(100.0)
                                .segmentCount(1)
                                .wordCount(10)
                                .build();
                sttSpeakerRepository.save(oldSpeaker);

                // When: Convert session audio again
                SttResultDto result = sttService.convertSessionAudio(sessionId, userId);

                // Then: Verify existing SessionStt is updated
                Optional<SessionStt> updatedSttOpt = sessionSttRepository.findBySessionId(sessionId);
                assertThat(updatedSttOpt).isPresent();

                SessionStt updatedStt = updatedSttOpt.get();
                assertThat(updatedStt.getId()).isEqualTo(existingStt.getId()); // Same entity
                assertThat(updatedStt.getFullText()).isEqualTo(result.getFullText()); // Updated
                assertThat(updatedStt.getLanguage()).isEqualTo(result.getLanguage()); // Updated

                // Verify old segments are replaced
                List<SttSegment> segments = sttSegmentRepository.findBySessionSttId(updatedStt.getId());
                assertThat(segments).hasSize(result.getSegments().size());
                assertThat(segments.stream().anyMatch(s -> s.getText().equals("Old segment"))).isFalse();

                // Verify old speakers are replaced
                List<SttSpeaker> speakers = sttSpeakerRepository.findBySessionSttId(updatedStt.getId());
                assertThat(speakers).hasSize(result.getSpeakers().size());
                assertThat(speakers.stream().anyMatch(s -> s.getSpeakerId().equals("Old Speaker"))).isFalse();
        }

        /**
         * Tests that exception is thrown when session does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Invalid sessionId</li>
         * <li><strong>When</strong>: Call convertSessionAudio(invalidSessionId)</li>
         * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
         * </ol>
         */
        @Test
        void testConvertSessionAudio_SessionNotFound() {
                // Given: Invalid sessionId
                Long invalidSessionId = 999L;

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.convertSessionAudio(invalidSessionId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Session not found");
        }

        /**
         * Tests that exception is thrown when session recording does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Session exists but SessionRecording does not</li>
         * <li><strong>When</strong>: Call convertSessionAudio(sessionId)</li>
         * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
         * </ol>
         */
        @Test
        void testConvertSessionAudio_RecordingNotFound() {
                // Given: Session exists but no recording
                Session sessionWithoutRecording = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .department(department)
                                .status(SessionStatus.TEMP_CREATED)
                                .build();
                sessionWithoutRecording = sessionRepository.save(sessionWithoutRecording);
                final Long sessionWithoutRecordingId = sessionWithoutRecording.getId();

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.convertSessionAudio(sessionWithoutRecordingId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Session recording not found");
        }

        /**
         * Tests that exception is thrown when audio file does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: SessionRecording exists but File is null</li>
         * <li><strong>When</strong>: Call convertSessionAudio(sessionId)</li>
         * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
         * </ol>
         */
        @Test
        void testConvertSessionAudio_FileNotFound() {
                // Given: SessionRecording exists but File is null
                recording.setFile(null);
                sessionRecordingRepository.save(recording);

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.convertSessionAudio(sessionId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Audio file not found");
        }

        /**
         * Tests that getSessionSttResult successfully retrieves STT results.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: SessionStt exists with segments and speakers</li>
         * <li><strong>When</strong>: Call getSessionSttResult(sessionId, userId)</li>
         * <li><strong>Then</strong>: Verify SttResultDto is returned with correct
         * data</li>
         * </ol>
         * 
         * <p>
         * Validation items:
         * <ul>
         * <li>SttResultDto is returned</li>
         * <li>fullText, segments, speakers, language, duration are correct</li>
         * <li>segments and speakers count match</li>
         * </ul>
         */
        @Test
        void testGetSessionSttResult_Success() {
                // Given: SessionStt with segments and speakers exists
                SessionStt sessionStt = SessionStt.builder()
                                .session(session)
                                .fullText("Test transcription text")
                                .language("ko")
                                .duration(300.0)
                                .build();

                SttSegment segment1 = SttSegment.builder()
                                .sessionStt(sessionStt)
                                .segmentId(0)
                                .start(0.0)
                                .end(5.0)
                                .text("First segment text")
                                .speaker("Speaker 1")
                                .build();

                SttSegment segment2 = SttSegment.builder()
                                .sessionStt(sessionStt)
                                .segmentId(1)
                                .start(5.0)
                                .end(10.0)
                                .text("Second segment text")
                                .speaker("Speaker 2")
                                .build();

                SttSpeaker speaker1 = SttSpeaker.builder()
                                .sessionStt(sessionStt)
                                .speakerId("Speaker 1")
                                .totalTime(100.0)
                                .segmentCount(1)
                                .wordCount(10)
                                .build();

                SttSpeaker speaker2 = SttSpeaker.builder()
                                .sessionStt(sessionStt)
                                .speakerId("Speaker 2")
                                .totalTime(200.0)
                                .segmentCount(1)
                                .wordCount(20)
                                .build();

                // Add segments and speakers to SessionStt and save (cascade will save children)
                sessionStt.getSegments().add(segment1);
                sessionStt.getSegments().add(segment2);
                sessionStt.getSpeakers().add(speaker1);
                sessionStt.getSpeakers().add(speaker2);
                sessionStt = sessionSttRepository.save(sessionStt);

                // When: Get session STT result
                SttResultDto result = sttService.getSessionSttResult(sessionId, userId);

                // Then: Verify result
                assertThat(result).isNotNull();
                assertThat(result.getFullText()).isEqualTo("Test transcription text");
                assertThat(result.getLanguage()).isEqualTo("ko");
                assertThat(result.getDuration()).isEqualTo(300.0);
                assertThat(result.getSegments()).hasSize(2);
                assertThat(result.getSpeakers()).hasSize(2);

                // Verify segment data
                assertThat(result.getSegments().get(0).getText()).isEqualTo("First segment text");
                assertThat(result.getSegments().get(0).getSpeaker()).isEqualTo("Speaker 1");
                assertThat(result.getSegments().get(1).getText()).isEqualTo("Second segment text");
                assertThat(result.getSegments().get(1).getSpeaker()).isEqualTo("Speaker 2");

                // Verify speaker data
                assertThat(result.getSpeakers().get(0).getSpeakerId()).isEqualTo("Speaker 1");
                assertThat(result.getSpeakers().get(0).getTotalTime()).isEqualTo(100.0);
                assertThat(result.getSpeakers().get(1).getSpeakerId()).isEqualTo("Speaker 2");
                assertThat(result.getSpeakers().get(1).getTotalTime()).isEqualTo(200.0);
        }

        /**
         * Tests that exception is thrown when session does not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Invalid sessionId</li>
         * <li><strong>When</strong>: Call getSessionSttResult(invalidSessionId,
         * userId)</li>
         * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
         * </ol>
         */
        @Test
        void testGetSessionSttResult_SessionNotFound() {
                // Given: Invalid sessionId
                Long invalidSessionId = 999L;

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.getSessionSttResult(invalidSessionId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Session not found");
        }

        /**
         * Tests that exception is thrown when STT results do not exist.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Session exists but SessionStt does not</li>
         * <li><strong>When</strong>: Call getSessionSttResult(sessionId, userId)</li>
         * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
         * </ol>
         */
        @Test
        void testGetSessionSttResult_SttResultsNotFound() {
                // Given: Session exists but SessionStt does not (setUp)

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.getSessionSttResult(sessionId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("STT results not found");
        }

        /**
         * Tests that exception is thrown when session ownership validation fails.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Session belongs to different user</li>
         * <li><strong>When</strong>: Call getSessionSttResult(sessionId,
         * otherUserId)</li>
         * <li><strong>Then</strong>: ClientException with FORBIDDEN is thrown</li>
         * </ol>
         */
        @Test
        void testGetSessionSttResult_SessionOwnershipValidation() {
                // Given: Create another user and session belonging to that user
                User otherUser = User.builder()
                                .email("other@example.com")
                                .username("Other User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                otherUser = userRepository.save(otherUser);

                Company otherCompany = Company.builder()
                                .name("Other Company")
                                .build();
                otherCompany = companyRepository.save(otherCompany);

                Department otherDepartment = Department.builder()
                                .name("Other Department")
                                .company(otherCompany)
                                .build();
                otherDepartment = departmentRepository.save(otherDepartment);

                Membership otherMembership = Membership.builder()
                                .user(otherUser)
                                .company(otherCompany)
                                .department(otherDepartment)
                                .role(MembershipRole.COMPANY_ADMIN)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membershipRepository.save(otherMembership);

                Session otherSession = Session.builder()
                                .company(otherCompany)
                                .createdBy(otherUser)
                                .department(otherDepartment)
                                .status(SessionStatus.UPLOAD_COMPLETED)
                                .build();
                otherSession = sessionRepository.save(otherSession);

                SessionStt otherSessionStt = SessionStt.builder()
                                .session(otherSession)
                                .fullText("Other user's transcription")
                                .language("ko")
                                .duration(100.0)
                                .build();
                sessionSttRepository.save(otherSessionStt);

                // Store session ID in final variable for lambda expression
                final Long otherSessionId = otherSession.getId();

                // When/Then: ClientException thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> sttService.getSessionSttResult(otherSessionId, userId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                assertThat(exception.getMessage()).contains("Session company does not match user's company");
        }

        private User createActiveMember(String email, Company memberCompany) {
                User member = User.builder()
                                .email(email)
                                .username(email)
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                member = userRepository.save(member);

                Membership memberMembership = Membership.builder()
                                .user(member)
                                .company(memberCompany)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membershipRepository.save(memberMembership);
                return member;
        }
}
