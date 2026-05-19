package meetings.accounts.validator;

import meetings.accounts.entity.EmailVerification;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 사용자 관련 비즈니스 규칙 검증 컴포넌트.
 *
 * <p>
 * 맥락: 회원가입 등 사용자 관련 비즈니스 로직이 처리되는 서비스 계층({@link RegistrationServiceImpl})에서 호출되어 데이터의 유효성을 검증한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>이메일 중복 여부 확인</li>
 *   <li>이메일 인증 완료 여부 확인</li>
 *   <li>필수 약관 동의 여부 확인</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 서비스 계층 요청 데이터 -> 비즈니스 규칙 검증 -> 검증 실패 시 ClientException 발생
 *
 * <p>
 * 부작용: 없음 (읽기 전용 검증 수행)
 *
 * Validator component for user-related business rules.
 * 
 * <p>
 * This class validates user-related business rules.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>Email duplication check</li>
 * <li>Email verification completion check</li>
 * <li>Required agreement acceptance check</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class UserValidator {
    
    private final UserRepository userRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    
    /**
     * 이메일이 이미 등록되어 있는지 검증한다.
     *
     * <p>
     * 맥락: 회원가입 단계에서 이메일 중복을 방지하기 위해 호출된다.
     *
     * <p>
     * 데이터 흐름: 이메일 주소 -> UserRepository 조회 -> 중복 시 예외 발생
     *
     * Validates that the email is not already registered.
     * 
     * <p>
     * This method is used to prevent email duplication during registration.
     * 
     * @param email Email to check (must not be null)
     * @throws ClientException if the email is already registered
     */
    public void validateEmailNotExists(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ClientException(ErrorCode.EMAIL_ALREADY_REGISTERED, 
                    "Email already registered. email=%s".formatted(email));
        }
    }
    
    /**
     * 이메일 인증이 완료되었는지 검증한다.
     *
     * <p>
     * 맥락: 최종 회원가입 완료 전, 해당 이메일의 인증 절차가 성공적으로 끝났는지 확인한다.
     *
     * <p>
     * 데이터 흐름: 이메일 주소 -> EmailVerificationRepository 조회 -> 미인증 시 예외 발생
     *
     * Validates that email verification is completed.
     * 
     * <p>
     * This method checks if email verification is completed during signup completion.
     * 
     * @param email Email to check (must not be null)
     * @throws ClientException if email verification is not completed
     */
    public void validateEmailVerified(String email) {
        Optional<EmailVerification> verification = emailVerificationRepository
                .findTopByEmailAndPurposeAndIsUsedTrueOrderByVerifiedAtDesc(email, "signup");
        
        if (verification.isEmpty() || verification.get().getVerifiedAt() == null) {
            throw new ClientException(ErrorCode.EMAIL_NOT_VERIFIED, 
                    "Email verification not completed. email=%s".formatted(email));
        }
    }
    
    /**
     * 모든 필수 약관에 동의했는지 검증한다.
     *
     * <p>
     * 맥락: 회원가입 완료 시 필수 약관(서비스 이용약관, 개인정보 처리방침, 14세 이상) 동의 여부를 확인한다.
     *
     * <p>
     * 데이터 흐름: 약관 동의 상태들 -> 논리 연산 확인 -> 미동의 항목 존재 시 예외 발생
     *
     * Validates that all required agreements are accepted.
     * 
     * <p>
     * Required agreements:
     * <ul>
     * <li>Terms of service (termsOfService)</li>
     * <li>Privacy policy (privacyPolicy)</li>
     * <li>Age 14 or older (over14)</li>
     * </ul>
     * 
     * @param termsOfService Terms of service agreement status (must not be null)
     * @param privacyPolicy Privacy policy agreement status (must not be null)
     * @param over14 Age 14 or older agreement status (must not be null)
     * @throws ClientException if required agreements are not accepted
     */
    public void validateRequiredAgreements(Boolean termsOfService, Boolean privacyPolicy, Boolean over14) {
        if (!termsOfService || !privacyPolicy || !over14) {
            throw new ClientException(ErrorCode.REQUIRED_AGREEMENTS_NOT_ACCEPTED, 
                    "Required agreements not accepted. termsOfService=%s, privacyPolicy=%s, over14=%s"
                            .formatted(termsOfService, privacyPolicy, over14));
        }
    }
}

