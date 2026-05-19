package meetings.accounts.repository;

import meetings.accounts.entity.EmailVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository interface for email verification data access.
 * 
 * <p>
 * This interface defines database operations for the EmailVerification entity.
 * Spring Data JPA automatically generates the implementation.
 */
public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

        /**
         * Finds the latest unused and unexpired verification code.
         * 
         * <p>
         * This method is used when verifying email verification codes.
         * 
         * @param email   Email address (must not be null)
         * @param purpose Verification purpose (must not be null, default: "signup")
         * @param now     Current time (must not be null, used for expiration
         *                comparison)
         * @return Optional containing EmailVerification if found, empty Optional
         *         otherwise
         */
        Optional<EmailVerification> findTopByEmailAndPurposeAndIsUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
                        String email, String purpose, LocalDateTime now);

        /**
         * Finds the latest verified verification code.
         * 
         * <p>
         * This method is used to check if email verification is completed during signup
         * completion.
         * 
         * @param email   Email address (must not be null)
         * @param purpose Verification purpose (must not be null, default: "signup")
         * @return Optional containing EmailVerification if found, empty Optional
         *         otherwise
         */
        Optional<EmailVerification> findTopByEmailAndPurposeAndIsUsedTrueOrderByVerifiedAtDesc(
                        String email, String purpose);

        /**
         * Deletes all email verification records for the specified email address.
         * 
         * <p>
         * 이메일 주소로 모든 이메일 인증 레코드를 삭제합니다.
         * 
         * <p>
         * This method is used during account deletion to clean up email verification
         * records.
         * Spring Data JPA automatically generates a DELETE query based on the method
         * name.
         * 
         * <p>
         * Query behavior:
         * <ul>
         * <li>Executes: {@code DELETE FROM email_verifications WHERE email = ?}</li>
         * <li>Uses the existing index on email field for efficient deletion</li>
         * <li>Deletes all records matching the email address, regardless of purpose or
         * status</li>
         * </ul>
         * 
         * @param email Email address to delete verification records for (must not be
         *              null)
         */
        void deleteByEmail(String email);
}
