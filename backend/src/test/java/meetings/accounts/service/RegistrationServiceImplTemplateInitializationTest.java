package meetings.accounts.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.SignupCompleteRequestDto;
import meetings.accounts.validator.UserValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceImplTemplateInitializationTest {

    @Mock
    private EmailVerificationRepository emailVerificationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserAgreementRepository userAgreementRepository;

    @Mock
    private UserValidator userValidator;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CompanyContextProvisioningService companyContextProvisioningService;

    @InjectMocks
    private RegistrationServiceImpl registrationService;

    @Test
    void completeSignup_EnsuresCompanyContextAfterUserAndAgreementCreation() {
        // Given
        SignupCompleteRequestDto request = SignupCompleteRequestDto.builder()
                .email("test@example.com")
                .name("Test User")
                .password("password123")
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();

        doNothing().when(userValidator).validateEmailVerified(request.getEmail());
        doNothing().when(userValidator).validateRequiredAgreements(
                request.getTermsOfService(),
                request.getPrivacyPolicy(),
                request.getOver14());
        doNothing().when(userValidator).validateEmailNotExists(request.getEmail());

        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-password");

        User savedUser = User.builder()
                .email(request.getEmail())
                .username(request.getName())
                .password("encoded-password")
                .isActive(true)
                .build();
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        when(userAgreementRepository.save(any(UserAgreement.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(companyContextProvisioningService.ensureCompanyContext(savedUser)).thenReturn(10L);

        // When
        User result = registrationService.completeSignup(request);

        // Then
        assertThat(result.getId()).isEqualTo(savedUser.getId());
        verify(companyContextProvisioningService).ensureCompanyContext(savedUser);
    }
}
