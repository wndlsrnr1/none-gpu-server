package meetings.admin.user.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.CompanyContextProvisioningService;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.accounts.service.model.UserDetailDto;
import meetings.admin.user.service.model.AdminUserCreateRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

/**
 * 관리자용 사용자 서비스 구현체
 *
 * <p>
 * 맥락: AdminUserService 인터페이스의 구현체로, 관리자용 사용자 관리 비즈니스 로직을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>BCrypt를 이용한 비밀번호 암호화 및 신규 사용자 영속화</li>
 *   <li>사용자 조회 및 활성 상태(isActive) 필드 업데이트</li>
 *   <li>목록 조회 시 정렬 필드 유효성 검증</li>
 *   <li>상세 조회 시 약관 동의 내역 포함 여부 결정 (목록 제외, 상세 포함)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminUserServiceImpl -> UserRepository -> DB
 *
 * <p>
 * 부작용: DB의 사용자 데이터 CUD 발생
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminUserServiceImpl implements AdminUserService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "email", "username", "createdAt", "updatedAt");

    private final UserRepository userRepository;
    private final UserAgreementRepository userAgreementRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyContextProvisioningService companyContextProvisioningService;

    @Override
    public UserDetailDto createUser(AdminUserCreateRequestDto request) {
        // Check email uniqueness
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ClientException(ErrorCode.EMAIL_ALREADY_REGISTERED,
                    "Email already exists: " + request.getEmail());

        }

        // Create user with encrypted password
        User user = User.builder()
                .email(request.getEmail())
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .type(UserType.ADMIN)
                .isActive(true)
                .build();

        user = userRepository.save(user);
        companyContextProvisioningService.ensureCompanyContext(user);

        return UserDetailDto.of(user, null);
    }

    @Override
    public void suspendAccount(Long userId) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Idempotent: if already suspended, just return successfully
        if (!user.getIsActive()) {
            return;
        }

        // Set isActive to false
        user.setIsActive(false);
        userRepository.save(user);
    }

    @Override
    public void reactivateAccount(Long userId) {
        // Find user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Idempotent: if already active, just return successfully
        if (user.getIsActive()) {
            return;
        }

        // Set isActive to true
        user.setIsActive(true);
        userRepository.save(user);
    }

    @Override
    public void grantAdminRole(Long actorUserId, Long targetUserId) {
        assertActiveAdminActor(actorUserId);
        assertDifferentUsers(actorUserId, targetUserId);

        User targetUser = findUser(targetUserId);
        if (targetUser.isAdmin()) {
            companyContextProvisioningService.ensureCompanyContext(targetUser);
            return;
        }

        targetUser.grantAdminRole();
        userRepository.save(targetUser);
        companyContextProvisioningService.ensureCompanyContext(targetUser);
    }

    @Override
    public void revokeAdminRole(Long actorUserId, Long targetUserId) {
        assertActiveAdminActor(actorUserId);
        assertDifferentUsers(actorUserId, targetUserId);

        User targetUser = findUser(targetUserId);
        if (!targetUser.isAdmin()) {
            return;
        }

        assertNotLastActiveAdmin(targetUser);
        targetUser.revokeAdminRole();
        userRepository.save(targetUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailDto getUserDetail(Long userId) {
        // Find user (no isActive check - admins can view inactive users)
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        // Find user agreement (optional)
        Optional<UserAgreement> agreementOptional = userAgreementRepository.findByUserId(userId);
        UserAgreement agreement = agreementOptional.orElse(null);

        // Convert to DTO and return
        return UserDetailDto.of(user, agreement);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDetailDto> listUsers(
            String keyword,
            UserType type,
            Boolean isActive,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            Pageable pageable) {

        // Validate sort fields
        validateSortFields(pageable);

        // Find users with filters
        Page<User> userPage = userRepository.findAllWithFilters(
                keyword, type, isActive,
                createdAtFrom, createdAtTo,
                updatedAtFrom, updatedAtTo,
                pageable);

        // Convert Page<User> to Page<UserDetailDto>
        // Note: UserAgreement is not loaded for list view (performance optimization)
        return userPage.map(user -> UserDetailDto.of(user, null));
    }

    /**
     * Validates sort fields in Pageable parameter.
     * 
     * <p>
     * This method ensures that only allowed sort fields are used in the query.
     * If sort is not specified (unsorted), validation is skipped.
     * 
     * <p>
     * Allowed sort fields:
     * <ul>
     * <li>email</li>
     * <li>username</li>
     * <li>createdAt</li>
     * <li>updatedAt</li>
     * </ul>
     * 
     * <p>
     * Throws ClientException with BAD_REQUEST error code if invalid sort field is
     * found.
     * 
     * @param pageable Pageable object containing sort information (must not be
     *                 null)
     * @throws ClientException if invalid sort field is found
     */
    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return; // sort가 없으면 검증 불필요
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(
                                field, ALLOWED_SORT_FIELDS));
            }
        });
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));
    }

    private void assertActiveAdminActor(Long actorUserId) {
        User actor = findUser(actorUserId);
        if (actor.isAdmin() && Boolean.TRUE.equals(actor.getIsActive())) {
            return;
        }

        throw new ClientException(ErrorCode.FORBIDDEN,
                "Active administrator role is required. actorUserId=%s".formatted(actorUserId));
    }

    private void assertDifferentUsers(Long actorUserId, Long targetUserId) {
        if (!actorUserId.equals(targetUserId)) {
            return;
        }

        throw new ClientException(ErrorCode.FORBIDDEN,
                "Administrators cannot change their own administrator role. userId=%s".formatted(actorUserId));
    }

    private void assertNotLastActiveAdmin(User targetUser) {
        if (!Boolean.TRUE.equals(targetUser.getIsActive())) {
            return;
        }

        long activeAdminCount = userRepository.countByTypeAndIsActive(UserType.ADMIN, true);
        if (activeAdminCount > 1) {
            return;
        }

        throw new ClientException(ErrorCode.FORBIDDEN,
                "Last active administrator cannot be demoted. userId=%s".formatted(targetUser.getId()));
    }
}
