package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.UserDetailDto;
import meetings.admin.user.service.AdminUserService;
import meetings.admin.user.service.model.AdminUserCreateRequestDto;
import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.VendorConfigRepository;
import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.entity.TemplateCategory;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.repository.FileRepository;
import meetings.wallet.service.WalletCreditService;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MinutesServiceIntegrationTest {

        @Autowired
        private MinutesService minutesService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private CompanyRepository companyRepository;

        @Autowired
        private MembershipRepository membershipRepository;

        @Autowired
        private meetings.minutes.repository.MinutesRepository minutesRepository;

        @Autowired
        private MinutesDocumentRepository minutesDocumentRepository;

        @Autowired
        private EntityManager entityManager;

        @Autowired
        private SessionRepository sessionRepository;

        @Autowired
        private VendorConfigRepository vendorConfigRepository;

        @Autowired
        private MinutesTemplateRepository minutesTemplateRepository;

        @Autowired
        private SessionRecordingRepository sessionRecordingRepository;

        @Autowired
        private FileRepository fileRepository;

        @Autowired
        private AdminUserService adminUserService;

        @MockBean
        private SttService sttService;

        @MockBean
        private org.springframework.mail.javamail.JavaMailSender javaMailSender;

        @MockBean(name = "googleClient")
        private MinutesClient minutesClient;

        @MockBean
        private WalletService walletService;

        @Test
        @DisplayName("Administrator created by admin service can list company-scoped minutes")
        void listMinutes_AllowsAdministratorCreatedByAdminUserService() {
                AdminUserCreateRequestDto request = AdminUserCreateRequestDto.builder()
                                .email("minutes-admin@example.com")
                                .username("Minutes Admin")
                                .password("password123")
                                .build();
                UserDetailDto admin = adminUserService.createUser(request);

                Page<MinutesResultDto> result = minutesService.list(
                                admin.getId(),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")));

                assertThat(result.getContent()).isEmpty();
                assertThat(membershipRepository.findByUserIdAndStatus(admin.getId(), MembershipStatus.ACTIVE))
                                .hasSize(1)
                                .first()
                                .extracting(Membership::getRole)
                                .isEqualTo(MembershipRole.COMPANY_ADMIN);
        }

        @Test
        @DisplayName("List minutes query fetches session recording duration without lazy recording lookup")
        void listMinutes_FetchesSessionRecordingForDurationColumn() {
                Company company = Company.builder().name("Duration Company").build();
                company.setCreatedAt(LocalDateTime.now());
                company.setUpdatedAt(LocalDateTime.now());
                company = companyRepository.save(company);

                User user = User.builder()
                                .email("duration@example.com")
                                .username("Duration User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);

                Membership membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setCreatedAt(LocalDateTime.now());
                membership.setUpdatedAt(LocalDateTime.now());
                membershipRepository.save(membership);

                for (int index = 1; index <= 3; index++) {
                        Session session = Session.builder()
                                        .company(company)
                                        .createdBy(user)
                                        .status(SessionStatus.STOPPED)
                                        .build();
                        session.setCreatedAt(LocalDateTime.now());
                        session.setUpdatedAt(LocalDateTime.now());
                        session = sessionRepository.save(session);

                        File audioFile = File.builder()
                                        .filePath("sessions/" + session.getId() + "/audio-" + index + ".wav")
                                        .sizeBytes(1024L * index)
                                        .extension("wav")
                                        .durationSec(60L * index)
                                        .build();
                        audioFile.setCreatedAt(LocalDateTime.now());
                        audioFile.setUpdatedAt(LocalDateTime.now());
                        audioFile = fileRepository.save(audioFile);

                        SessionRecording recording = SessionRecording.builder()
                                        .session(session)
                                        .file(audioFile)
                                        .durationSec(60L * index)
                                        .build();
                        sessionRecordingRepository.save(recording);

                        meetings.minutes.entity.Minutes minutes = meetings.minutes.entity.Minutes.builder()
                                        .session(session)
                                        .createdBy(user)
                                        .title("Duration Minutes " + index)
                                        .summary("Duration summary")
                                        .fullContent("Duration content")
                                        .meetingAt(LocalDateTime.now().minusDays(index))
                                        .templateName("Default Template")
                                        .build();
                        minutesRepository.save(minutes);
                }

                entityManager.flush();
                entityManager.clear();

                Page<meetings.minutes.entity.Minutes> minutesPage = minutesRepository.findAllWithFilters(
                                company.getId(),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")));

                assertThat(minutesPage.getContent()).hasSize(3);
                minutesPage.getContent().forEach(minutes -> {
                        assertThat(Hibernate.isInitialized(minutes.getSession())).isTrue();
                        assertThat(Hibernate.isInitialized(minutes.getSession().getRecording())).isTrue();
                });
                assertThat(minutesPage.map(MinutesResultDto::of).getContent())
                                .extracting(MinutesResultDto::getDurationSec)
                                .containsExactlyInAnyOrder(60L, 120L, 180L);
        }

        @Test
        @DisplayName("List minutes query includes document cache size by session")
        void listMinutes_IncludesDocumentCacheSizeBySession() {
                Company company = Company.builder().name("Document Size Company").build();
                company.setCreatedAt(LocalDateTime.now());
                company.setUpdatedAt(LocalDateTime.now());
                company = companyRepository.save(company);

                User user = User.builder()
                                .email("document-size@example.com")
                                .username("Document Size User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);

                Membership membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setCreatedAt(LocalDateTime.now());
                membership.setUpdatedAt(LocalDateTime.now());
                membershipRepository.save(membership);

                Session sessionWithDocuments = saveCompletedSession(company, user);
                meetings.minutes.entity.Minutes minutesWithDocuments = saveMinutes(
                                sessionWithDocuments,
                                user,
                                "A 문서 캐시 있음"
                );
                saveDocument(sessionWithDocuments, minutesWithDocuments, MinutesDocumentFormat.PDF, 1024L, FileStatus.AVAILABLE);
                saveDocument(sessionWithDocuments, minutesWithDocuments, MinutesDocumentFormat.TXT, 512L, FileStatus.AVAILABLE);
                saveDocument(sessionWithDocuments, minutesWithDocuments, MinutesDocumentFormat.DOCX, 4096L, FileStatus.DELETED);

                Session sessionWithoutDocuments = saveCompletedSession(company, user);
                saveMinutes(sessionWithoutDocuments, user, "B 문서 캐시 없음");

                entityManager.flush();
                entityManager.clear();

                Page<MinutesResultDto> result = minutesService.list(
                                user.getId(),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "title")));

                assertThat(result.getContent()).hasSize(2);
                assertThat(result.getContent())
                                .extracting(MinutesResultDto::getTitle, MinutesResultDto::getDocumentSizeBytes)
                                .containsExactly(
                                                org.assertj.core.groups.Tuple.tuple("A 문서 캐시 있음", 1536L),
                                                org.assertj.core.groups.Tuple.tuple("B 문서 캐시 없음", 0L)
                                );
        }

        @Test
        @DisplayName("List minutes combines keyword and template category filter")
        void listMinutes_FiltersByKeywordAndTemplateCategory() {
                Company company = Company.builder().name("Category Filter Company").build();
                company.setCreatedAt(LocalDateTime.now());
                company.setUpdatedAt(LocalDateTime.now());
                company = companyRepository.save(company);

                User user = User.builder()
                                .email("category-filter@example.com")
                                .username("Category Filter User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);

                Membership membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setCreatedAt(LocalDateTime.now());
                membership.setUpdatedAt(LocalDateTime.now());
                membershipRepository.save(membership);

                TemplateCategory planningCategory = saveTemplateCategory(company, "기획");
                TemplateCategory reviewCategory = saveTemplateCategory(company, "리뷰");
                saveTemplate(company, planningCategory, "기획 회의록");
                saveTemplate(company, reviewCategory, "리뷰 회의록");

                saveMinutes(saveCompletedSession(company, user), user, "주인국 기획 회의", "기획 회의록");
                saveMinutes(saveCompletedSession(company, user), user, "주인국 리뷰 회의", "리뷰 회의록");
                saveMinutes(saveCompletedSession(company, user), user, "다른 기획 회의", "기획 회의록");

                entityManager.flush();
                entityManager.clear();

                Page<MinutesResultDto> result = minutesService.list(
                                user.getId(),
                                "주인국",
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                planningCategory.getId(),
                                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "title")));

                assertThat(result.getContent())
                                .extracting(MinutesResultDto::getTitle)
                                .containsExactly("주인국 기획 회의");
        }

        @Test
        @DisplayName("Generate minutes successfully using Google Strategy")
        void generateMinutes_Success() {
                // 1. Setup Data
                Company company = Company.builder().name("Test Company").build();
                company.setCreatedAt(LocalDateTime.now());
                company.setUpdatedAt(LocalDateTime.now());
                company = companyRepository.save(company);

                User user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);

                Membership membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setCreatedAt(LocalDateTime.now());
                membership.setUpdatedAt(LocalDateTime.now());
                membershipRepository.save(membership);

                Session session = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .status(SessionStatus.RECORDING)
                                .build();
                session.setCreatedAt(LocalDateTime.now());
                session.setUpdatedAt(LocalDateTime.now());
                session = sessionRepository.save(session);

                // 2. Setup Config & Template

                VendorConfig config = VendorConfig.builder()
                                .vendorName("Google")
                                .configAlias("google-gemini")
                                .baseUrl("https://example.com")
                                .apiKey("key")
                                .isActive(true)
                                .build();

                ObjectMapper mapper = new ObjectMapper();
                ReflectionTestUtils.setField(config, "config", mapper.createObjectNode());
                vendorConfigRepository.save(config);

                MinutesTemplate template = MinutesTemplate.builder()
                                .company(company)
                                .name("Default Template")
                                .prompt("Template Prompt")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .useSummary(true)
                                .useRemarks(true)
                                .build();
                minutesTemplateRepository.save(template);

                // 3. Mock External Services
                SttResultDto sttResult = SttResultDto.builder()
                                .fullText("This is a meeting transcript.")
                                .build();
                when(sttService.getSessionSttResult(eq(session.getId()), eq(user.getId()))).thenReturn(sttResult);

                // Create proper structured response
                meetings.minutes.client.model.AiSchedule schedule = meetings.minutes.client.model.AiSchedule.builder()
                                .name("Test Action Item")
                                .dueAt("2024-01-01 10:00")
                                .speaker("John")
                                .originText("John will do this.")
                                .build();

                AiMinutesResponse parsedResponse = AiMinutesResponse.builder()
                                .title("Test Meeting")
                                .summary("Generated Summary")
                                .remarks("Generated Remarks")
                                .participants(List.of("John", "Jane"))
                                .schedules(List.of(schedule))
                                .build();

                MinutesGenerationResponse aiResponse = MinutesGenerationResponse.builder()
                                .parsedResponse(parsedResponse)
                                .rawContent(null)
                                .parsed(true)

                                .build();
                when(minutesClient.generate(any(MinutesGenerationRequest.class)))
                                .thenReturn(aiResponse);

                // Create SessionRecording and File for wallet deduction
                File audioFile = File.builder()
                                .filePath("sessions/" + session.getId() + "/audio.wav")
                                .sizeBytes(1024L)
                                .extension("wav")
                                .durationSec(120L) // 2 minutes
                                .build();
                audioFile.setCreatedAt(LocalDateTime.now());
                audioFile.setUpdatedAt(LocalDateTime.now());
                audioFile = fileRepository.save(audioFile);

                SessionRecording recording = SessionRecording.builder()
                                .session(session)
                                .file(audioFile)
                                .durationSec(120L)
                                .build();
                sessionRecordingRepository.save(recording);

                doNothing().when(walletService).useCredit(any(), any());
                when(walletService.getWallet(eq(company.getId()))).thenReturn(WalletDto.builder()
                                .companyId(company.getId())
                                .creditBalance(600L)
                                .storageBytes(1_000_000L)
                                .storageExpiresAt(LocalDateTime.now().plusDays(1))
                                .build());

                // 4. Execute
                LocalDateTime meetingDateTime = LocalDateTime.now();
                MinutesGenerationRequestDto requestDto = MinutesGenerationRequestDto.builder()
                                .sessionId(session.getId())
                                .templateId(template.getId())
                                .meetingDateTime(meetingDateTime)
                                .build();

                MinutesResultDto minutesDto = minutesService.generateMinutes(user, requestDto);

                // 5. Verify
                assertThat(minutesDto).isNotNull();
                assertThat(minutesDto.getSummary()).isEqualTo("Generated Summary");
                assertThat(minutesDto.getRemarks()).isEqualTo("Generated Remarks");
                assertThat(minutesDto.getTitle()).isEqualTo("Test Meeting");
                assertThat(minutesDto.getFullContent()).isEqualTo("This is a meeting transcript.");
                assertThat(minutesDto.getTemplateName()).isEqualTo("Default Template");
                assertThat(minutesDto.getCreatedById()).isEqualTo(user.getId());
                assertThat(minutesDto.getSchedules()).hasSize(1);
                assertThat(minutesDto.getSchedules().get(0).getName()).isEqualTo("Test Action Item");

                // Verify Schedules via Repository
                meetings.minutes.entity.Minutes savedMinutes = minutesRepository.findById(minutesDto.getId())
                                .orElseThrow();
                assertThat(savedMinutes.getRemarks()).isEqualTo("Generated Remarks");
                assertThat(savedMinutes.getAdditionalFieldsJson()).isNull();
                assertThat(savedMinutes.getSchedules()).hasSize(1);
                meetings.minutes.entity.MinutesSchedule savedSchedule = savedMinutes.getSchedules().get(0);
                assertThat(savedSchedule.getName()).isEqualTo("Test Action Item");
                assertThat(savedSchedule.getSpeaker()).isEqualTo("John");
                assertThat(savedSchedule.getDueAt()).isEqualTo(LocalDateTime.of(2024, 1, 1, 10, 0));

                // Verify wallet credit deduction
                verify(walletService, times(1)).useCredit(eq(company.getId()), any());
                ArgumentCaptor<MinutesGenerationRequest> aiRequestCaptor =
                                ArgumentCaptor.forClass(MinutesGenerationRequest.class);
                verify(minutesClient).generate(aiRequestCaptor.capture());
                assertThat(aiRequestCaptor.getValue().getUserPrompt()).isEqualTo("Template Prompt");
        }

        @Test
        @DisplayName("Generate minutes: Should succeed even if wallet deduction fails")
        void testGenerateMinutes_WalletDeductionFailure_StillSucceeds() {
                // 1. Setup Data (same as generateMinutes_Success)
                Company company = Company.builder().name("Test Company").build();
                company.setCreatedAt(LocalDateTime.now());
                company.setUpdatedAt(LocalDateTime.now());
                company = companyRepository.save(company);

                User user = User.builder()
                                .email("test2@example.com")
                                .username("Test User 2")
                                .password("password")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);

                Membership membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .role(MembershipRole.COMPANY_USER)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setCreatedAt(LocalDateTime.now());
                membership.setUpdatedAt(LocalDateTime.now());
                membershipRepository.save(membership);

                Session session = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .status(SessionStatus.RECORDING)
                                .build();
                session.setCreatedAt(LocalDateTime.now());
                session.setUpdatedAt(LocalDateTime.now());
                session = sessionRepository.save(session);

                // 2. Setup Config & Template

                VendorConfig config = VendorConfig.builder()
                                .vendorName("Google")
                                .configAlias("google-gemini")
                                .baseUrl("https://example.com")
                                .apiKey("key")
                                .isActive(true)
                                .build();

                ObjectMapper mapper = new ObjectMapper();
                ReflectionTestUtils.setField(config, "config", mapper.createObjectNode());
                vendorConfigRepository.save(config);

                MinutesTemplate template = MinutesTemplate.builder()
                                .company(company)
                                .name("Default Template")
                                .prompt("Template Prompt")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .useSummary(true)
                                .build();
                minutesTemplateRepository.save(template);

                // 3. Mock External Services
                SttResultDto sttResult = SttResultDto.builder()
                                .fullText("This is a meeting transcript.")
                                .build();
                when(sttService.getSessionSttResult(eq(session.getId()), eq(user.getId()))).thenReturn(sttResult);

                AiMinutesResponse parsedResponse = AiMinutesResponse.builder()
                                .title("Test Meeting")
                                .summary("Generated Summary")
                                .participants(List.of("John", "Jane"))
                                .schedules(List.of())
                                .build();

                MinutesGenerationResponse aiResponse = MinutesGenerationResponse.builder()
                                .parsedResponse(parsedResponse)
                                .rawContent(null)
                                .parsed(true)
                                .build();
                when(minutesClient.generate(any(MinutesGenerationRequest.class)))
                                .thenReturn(aiResponse);

                // Create SessionRecording and File for wallet deduction
                File audioFile = File.builder()
                                .filePath("sessions/" + session.getId() + "/audio.wav")
                                .sizeBytes(1024L)
                                .extension("wav")
                                .durationSec(120L) // 2 minutes
                                .build();
                audioFile.setCreatedAt(LocalDateTime.now());
                audioFile.setUpdatedAt(LocalDateTime.now());
                audioFile = fileRepository.save(audioFile);

                SessionRecording recording = SessionRecording.builder()
                                .session(session)
                                .file(audioFile)
                                .durationSec(120L)
                                .build();
                sessionRecordingRepository.save(recording);

                // Mock wallet deduction failure (unexpected exception)
                // This will be caught and logged by WalletCreditServiceImpl without re-throwing
                doThrow(new RuntimeException("Unexpected database error"))
                                .when(walletService).useCredit(any(), any());
                when(walletService.getWallet(eq(company.getId()))).thenReturn(WalletDto.builder()
                                .companyId(company.getId())
                                .creditBalance(600L)
                                .storageBytes(1_000_000L)
                                .storageExpiresAt(LocalDateTime.now().plusDays(1))
                                .build());

                // 4. Execute
                LocalDateTime meetingDateTime = LocalDateTime.now();
                MinutesGenerationRequestDto requestDto = MinutesGenerationRequestDto.builder()
                                .sessionId(session.getId())
                                .templateId(template.getId())
                                .meetingDateTime(meetingDateTime)
                                .build();

                // When: Generate minutes (wallet deduction fails)
                MinutesResultDto minutesDto = minutesService.generateMinutes(user, requestDto);

                // Then: Minutes generation should still succeed
                assertThat(minutesDto).isNotNull();
                assertThat(minutesDto.getSummary()).isEqualTo("Generated Summary");
                assertThat(minutesDto.getTitle()).isEqualTo("Test Meeting");

                // Verify wallet deduction was attempted (exception was caught and logged)
                verify(walletService, times(1)).useCredit(eq(company.getId()), any());
        }

        private Session saveCompletedSession(Company company, User user) {
                Session session = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .status(SessionStatus.COMPLETED)
                                .build();
                session.setCreatedAt(LocalDateTime.now());
                session.setUpdatedAt(LocalDateTime.now());
                return sessionRepository.save(session);
        }

        private meetings.minutes.entity.Minutes saveMinutes(Session session, User user, String title) {
                return saveMinutes(session, user, title, "기본 템플릿");
        }

        private meetings.minutes.entity.Minutes saveMinutes(Session session, User user, String title, String templateName) {
                meetings.minutes.entity.Minutes minutes = meetings.minutes.entity.Minutes.builder()
                                .session(session)
                                .createdBy(user)
                                .title(title)
                                .summary("문서 용량 테스트 요약")
                                .fullContent("문서 용량 테스트 본문")
                                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                                .templateName(templateName)
                                .build();
                return minutesRepository.save(minutes);
        }

        private TemplateCategory saveTemplateCategory(Company company, String name) {
                TemplateCategory category = TemplateCategory.builder()
                                .company(company)
                                .name(name)
                                .build();
                category.setCreatedAt(LocalDateTime.now());
                category.setUpdatedAt(LocalDateTime.now());
                entityManager.persist(category);
                return category;
        }

        private MinutesTemplate saveTemplate(Company company, TemplateCategory category, String name) {
                MinutesTemplate template = MinutesTemplate.builder()
                                .company(company)
                                .category(category)
                                .name(name)
                                .prompt("Template Prompt")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .useSummary(true)
                                .build();
                return minutesTemplateRepository.save(template);
        }

        private void saveDocument(
                        Session session,
                        meetings.minutes.entity.Minutes minutes,
                        MinutesDocumentFormat format,
                        long sizeBytes,
                        FileStatus status) {
                File documentFile = File.builder()
                                .filePath("sessions/%d/minutes-documents/%s.%s".formatted(
                                                session.getId(),
                                                format.name().toLowerCase(),
                                                format.getExtension()))
                                .sizeBytes(sizeBytes)
                                .extension(format.getExtension())
                                .status(status)
                                .build();
                documentFile.setCreatedAt(LocalDateTime.now());
                documentFile.setUpdatedAt(LocalDateTime.now());
                documentFile = fileRepository.save(documentFile);

                minutesDocumentRepository.save(MinutesDocument.builder()
                                .sessionId(session.getId())
                                .minutesId(minutes.getId())
                                .format(format)
                                .file(documentFile)
                                .build());
        }
}
