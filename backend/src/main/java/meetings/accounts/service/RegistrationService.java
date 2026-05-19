package meetings.accounts.service;

import meetings.accounts.entity.User;
import meetings.accounts.service.model.SignupCompleteRequestDto;

/**
 * Service interface for handling registration-related business logic.
 * 
 * <p>
 * This interface defines the contract for the registration process.
 * Uses interfaces to separate implementation from contract, following Effective Java Item 20 principle.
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
public interface RegistrationService {
    
    /**
     * Requests an email verification code.
     * 
     * <p>
     * This method generates a 6-digit random number and sends it via email.
     * The verification code is valid for 10 minutes.
     * 
     * @param email Email address to receive the verification code (must not be null)
     */
    void requestEmailVerification(String email);
    
    /**
     * Verifies an email verification code.
     * 
     * <p>
     * This method checks if the provided verification code is valid,
     * and marks it as used if valid.
     * 
     * @param email Email address to verify (must not be null)
     * @param code Verification code (6-digit number, must not be null)
     * @throws meetings.common.exception.ClientException if the code does not match or is expired
     */
    void verifyEmailCode(String email, String code);
    
    /**
     * Completes user registration.
     * 
     * <p>
     * This method processes registration for users who have completed email verification.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Email verification must be completed</li>
     * <li>All required agreements must be accepted</li>
     * <li>Email must not be duplicated</li>
     * </ul>
     * 
     * @param request Signup completion request DTO (must not be null)
     * @return Created user entity
     * @throws meetings.common.exception.ClientException if business rules are violated
     */
    User completeSignup(SignupCompleteRequestDto request);
}

