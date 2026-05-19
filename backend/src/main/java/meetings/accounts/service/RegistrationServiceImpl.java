package meetings.accounts.service;

import meetings.accounts.entity.EmailVerification;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.SignupCompleteRequestDto;
import meetings.accounts.validator.UserValidator;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

/**
 * Service implementation class for handling registration-related business
 * logic.
 * 
 * <p>
 * This class is an implementation of the {@link RegistrationService} interface,
 * implementing business logic such as email verification and signup completion.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Email verification code sending and validation</li>
 * <li>Signup completion processing</li>
 * <li>Business rule validation</li>
 * <li>Transaction management</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RegistrationServiceImpl implements RegistrationService {

        private final EmailVerificationRepository emailVerificationRepository;
        private final UserRepository userRepository;
        private final UserAgreementRepository userAgreementRepository;
        private final UserValidator userValidator;
        private final EmailService emailService;
        private final PasswordEncoder passwordEncoder;
        private final CompanyContextProvisioningService companyContextProvisioningService;

        @Override
        public void requestEmailVerification(String email) {
                Random random = new Random();
                String code = String.format("%06d", random.nextInt(1000000));

                LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(10);

                EmailVerification verification = EmailVerification.builder()
                                .email(email)
                                .code(code)
                                .purpose("signup")
                                .expiresAt(expiresAt)
                                .build();

                emailVerificationRepository.save(verification);
                emailService.sendVerificationEmail(email, code);
        }

        @Override
        public void verifyEmailCode(String email, String code) {
                LocalDateTime now = LocalDateTime.now();
                EmailVerification verification = emailVerificationRepository
                                .findTopByEmailAndPurposeAndIsUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
                                                email, "signup", now)
                                .orElseThrow(() -> new ClientException(ErrorCode.INVALID_VERIFICATION_CODE,
                                                "Verification code expired or not found. email=%s".formatted(email)));

                if (!verification.getCode().equals(code)) {
                        throw new ClientException(ErrorCode.INVALID_VERIFICATION_CODE,
                                        "Verification code does not match. email=%s".formatted(email));
                }

                verification.markAsUsed();
                emailVerificationRepository.save(verification);
        }

        @Override
        public User completeSignup(SignupCompleteRequestDto request) {
                userValidator.validateEmailVerified(request.getEmail());
                userValidator.validateRequiredAgreements(
                                request.getTermsOfService(),
                                request.getPrivacyPolicy(),
                                request.getOver14());
                userValidator.validateEmailNotExists(request.getEmail());

                String encodedPassword = passwordEncoder.encode(request.getPassword());

                User user = User.builder()
                                .email(request.getEmail())
                                .username(request.getName())
                                .password(encodedPassword)
                                .type(UserType.USER)
                                .isActive(true)
                                .build();

                User savedUser = userRepository.save(user);

                UserAgreement agreement = UserAgreement.builder()
                                .user(savedUser)
                                .termsOfService(request.getTermsOfService())
                                .privacyPolicy(request.getPrivacyPolicy())
                                .over14(request.getOver14())
                                .marketingOptIn(request.getMarketingOptIn())
                                .build();

                userAgreementRepository.save(agreement);

                companyContextProvisioningService.ensureCompanyContext(savedUser);

                return savedUser;
        }
}
