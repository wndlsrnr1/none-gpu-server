package meetings.accounts.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.UserDto;
import meetings.accounts.service.model.UserDetailDto;
import meetings.accounts.service.model.UserUpdateRequestDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service implementation class for handling user-related business logic.
 * 
 * <p>
 * This class is an implementation of the {@link UserService} interface,
 * implementing business logic such as account deletion.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Account deletion with password verification</li>
 * <li>Account deletion eligibility checks</li>
 * <li>Transaction management</li>
 * <li>Data access through repositories</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserAgreementRepository userAgreementRepository;
    private final EmailVerificationRepository emailVerificationRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void deleteAccount(Long userId, String currentPassword) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. userId=%s".formatted(userId));
        }

        // Verify password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new ClientException(ErrorCode.INVALID_PASSWORD,
                    "Current password is incorrect. userId=%s".formatted(userId));
        }

        // Check if account can be deleted
        if (!checkIfPossibleToDelete(userId)) {
            throw new ClientException(ErrorCode.ACCOUNT_CANNOT_BE_DELETED,
                    "Account cannot be deleted. userId=%s".formatted(userId));
        }

        // Delete related entities
        // 1. Delete UserAgreement
        Optional<UserAgreement> agreement = userAgreementRepository.findByUserId(userId);
        if (agreement.isPresent()) {
            // Release the relationship before deletion to prevent Hibernate
            // TransientObjectException
            user.setAgreement(null);
            userAgreementRepository.delete(agreement.get());
        }

        // 2. Set Order user_id to NULL (break foreign key relationship)
        // Note: This uses native query to directly update the database column.
        // This is a temporary solution until Order.user_id is made nullable.
        orderRepository.setUserIdToNullByUserId(userId);

        // 3. Delete EmailVerification records (optional cleanup)
        // Note: EmailVerification is not critical for account deletion,
        // but we clean it up for data consistency
        // Uses direct delete query instead of loading all records into memory
        emailVerificationRepository.deleteByEmail(user.getEmail());

        // 4. Delete User
        // Note: Memberships will be automatically deleted due to cascade configuration
        userRepository.delete(user);
    }

    @Override
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. userId=%s".formatted(userId));
        }

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new ClientException(ErrorCode.INVALID_PASSWORD,
                    "Current password is incorrect. userId=%s".formatted(userId));
        }

        // Encode new password
        String encodedNewPassword = passwordEncoder.encode(newPassword);

        // Update password
        user.setPassword(encodedNewPassword);
        userRepository.save(user);
    }

    @Override
    public boolean checkIfPossibleToDelete(Long userId) {
        // Stub method: always returns true for now
        // Future implementation may check:
        // - Active subscriptions
        // - Pending orders
        // - Active sessions
        // - Other business constraints
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getCurrentUser(Long userId) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. userId=%s".formatted(userId));
        }

        // Convert to DTO and return
        return UserDto.of(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailDto getUserProfileDetail(Long userId) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. userId=%s".formatted(userId));
        }

        // Find user agreement (optional)
        Optional<UserAgreement> agreementOptional = userAgreementRepository.findByUserId(userId);
        UserAgreement agreement = agreementOptional.orElse(null);

        // Convert to DTO and return
        return UserDetailDto.of(user, agreement);
    }

    @Override
    public void updateUser(Long userId, UserUpdateRequestDto userUpdateRequestDto) {
        // Find user to ensure existence and check status
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. userId=%s".formatted(userId));
        }

        // Update user info using repository
        userRepository.updateInfo(userId, userUpdateRequestDto.getUsername(), userUpdateRequestDto.getPhoneNumber());
    }
}
