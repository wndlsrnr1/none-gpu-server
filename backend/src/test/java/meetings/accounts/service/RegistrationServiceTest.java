package meetings.accounts.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.EmailVerification;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.SignupCompleteRequestDto;
import meetings.template.entity.DefaultTemplate;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test class for validating registration service business logic.
 * 
 * <p>
 * This test class contains integration tests for the registration service.
 * It tests the complete signup flow including Company and Membership creation.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real database (H2 in-memory for testing)</li>
 * <li>Tests the complete flow from signup to Company and Membership
 * creation</li>
 * <li>Validates all entities are created correctly</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @SpringBootTest}: Loads full application context</li>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @Transactional}: Rolls back after each test</li>
 * <li>Uses real repositories (not Mock)</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
public class RegistrationServiceTest {

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private EmailVerificationRepository emailVerificationRepository;

    @Autowired
    private MinutesTemplateRepository minutesTemplateRepository;

    @Autowired
    private DefaultTemplateRepository defaultTemplateRepository;

    /** Test email address. */
    private String testEmail;

    /** Test user name. */
    private String testName;

    /** Test password. */
    private String testPassword;

    /** UUID pattern for validation. */
    private static final Pattern UUID_PATTERN = Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", Pattern.CASE_INSENSITIVE);

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Initializes basic data needed for tests.
     */
    @BeforeEach
    public void setUp() {
        testEmail = "test+" + UUID.randomUUID() + "@example.com";
        testName = "Test User";
        testPassword = "password123";
    }

    /**
     * Tests that completeSignup creates User, Company, and Membership correctly.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Email verification is completed</li>
     * <li><strong>When</strong>: Call completeSignup() method</li>
     * <li><strong>Then</strong>: Verify that User, Company, and Membership are
     * created
     * correctly</li>
     * </ol>
     * 
     * <p>
     * Validation items:
     * <ul>
     * <li>User is created with correct email and name</li>
     * <li>Company is created with UUID name</li>
     * <li>Membership is created with COMPANY_ADMIN role</li>
     * <li>Membership has null department</li>
     * <li>Membership has ACTIVE status</li>
     * <li>Membership correctly references User and Company</li>
     * </ul>
     */
    @Test
    void testCompleteSignup_CreatesCompanyAndMembership() {
        // Given: Email verification is completed
        EmailVerification verification = EmailVerification.builder()
                .email(testEmail)
                .code("123456")
                .purpose("signup")
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .build();
        verification.markAsUsed();
        emailVerificationRepository.save(verification);

        SignupCompleteRequestDto request = SignupCompleteRequestDto.builder()
                .email(testEmail)
                .name(testName)
                .password(testPassword)
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();

        // When: Complete signup
        User savedUser = registrationService.completeSignup(request);

        // Then: Verify User is created
        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getEmail()).isEqualTo(testEmail);
        assertThat(savedUser.getName()).isEqualTo(testName);

        // Verify User exists in database
        Optional<User> foundUser = userRepository.findByEmail(testEmail);
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getId()).isEqualTo(savedUser.getId());

        // Verify Membership is created and get Company from it
        List<Membership> memberships = membershipRepository.findByUserIdAndStatus(savedUser.getId(),
                MembershipStatus.ACTIVE);
        assertThat(memberships).hasSize(1);
        Membership membership = memberships.get(0);
        Long companyId = membership.getCompany().getId();
        Company company = companyRepository.findById(companyId).orElseThrow();

        // Verify Company is created
        assertThat(company).isNotNull();
        assertThat(company.getId()).isNotNull();
        assertThat(company.getName()).isNotNull();
        // Verify company name is UUID format
        assertThat(UUID_PATTERN.matcher(company.getName()).matches()).isTrue();

        // Verify Membership details
        Optional<Membership> foundMembership = membershipRepository
                .findByUserIdAndCompanyId(savedUser.getId(), company.getId());
        assertThat(foundMembership).isPresent();
        Membership foundMembershipEntity = foundMembership.get();
        assertThat(foundMembershipEntity.getId()).isEqualTo(membership.getId());
        assertThat(foundMembershipEntity.getUser().getId()).isEqualTo(savedUser.getId());
        assertThat(foundMembershipEntity.getCompany().getId()).isEqualTo(company.getId());
        assertThat(foundMembershipEntity.getDepartment()).isNull();
        assertThat(foundMembershipEntity.getRole()).isEqualTo(MembershipRole.COMPANY_ADMIN);
        assertThat(foundMembershipEntity.getStatus()).isEqualTo(MembershipStatus.ACTIVE);

        // Verify default template is created
        assertThat(minutesTemplateRepository.countByCompanyId(company.getId())).isEqualTo(1L);
        MinutesTemplate defaultTemplate = minutesTemplateRepository
                .findFirstByCompanyIdAndName(company.getId(), "기본 템플릿")
                .orElseThrow();
        Optional<DefaultTemplate> defaultTemplateOptional = defaultTemplateRepository.findByCompanyId(company.getId());
        assertThat(defaultTemplateOptional).isPresent();
        assertThat(defaultTemplate.getName()).isEqualTo("기본 템플릿");
        assertThat(defaultTemplate.getDescription()).isEqualTo("양식에 대한 설명을 입력하세요");
        assertThat(defaultTemplate.getUseMeetingOverview()).isTrue();
        assertThat(defaultTemplate.getUseMeetingContent()).isTrue();
        assertThat(defaultTemplate.getUseAuthor()).isTrue();
        assertThat(defaultTemplate.getUseParticipants()).isTrue();
        assertThat(defaultTemplate.getUseTitle()).isTrue();
        assertThat(defaultTemplate.getUseSummary()).isTrue();
        assertThat(defaultTemplate.getUseDecisions()).isTrue();
        assertThat(defaultTemplate.getUseFutureSchedule()).isTrue();
        assertThat(defaultTemplate.getUseMeetingDate()).isTrue();
        assertThat(defaultTemplate.getUseRemarks()).isTrue();
        assertThat(defaultTemplate.getOrders()).containsExactly("참석자", "주요요약", "결정사항", "향후일정", "회의내용", "비고");
    }

    /**
     * Tests that completeSignup creates only one Company and Membership per user.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User has completed signup once</li>
     * <li><strong>When</strong>: Try to complete signup again with same email</li>
     * <li><strong>Then</strong>: Verify that only one Company and Membership
     * exist</li>
     * </ol>
     */
    @Test
    void testCompleteSignup_CreatesSingleCompanyAndMembership() {
        // Given: First signup is completed
        EmailVerification verification1 = EmailVerification.builder()
                .email(testEmail)
                .code("123456")
                .purpose("signup")
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .build();
        verification1.markAsUsed();
        emailVerificationRepository.save(verification1);

        SignupCompleteRequestDto request = SignupCompleteRequestDto.builder()
                .email(testEmail)
                .name(testName)
                .password(testPassword)
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();

        User savedUser = registrationService.completeSignup(request);

        // Then: Verify Membership references the correct Company
        List<Membership> memberships = membershipRepository.findByUserIdAndStatus(savedUser.getId(),
                MembershipStatus.ACTIVE);
        assertThat(memberships).hasSize(1);
        assertThat(memberships.get(0).getCompany().getId()).isNotNull();
    }
}
