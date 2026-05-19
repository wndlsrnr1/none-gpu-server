package meetings.admin.user.service;

import meetings.accounts.entity.UserType;
import meetings.accounts.service.model.UserDetailDto;
import meetings.admin.user.service.model.AdminUserCreateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

/**
 * 관리자용 사용자 서비스 인터페이스
 *
 * <p>
 * 맥락: 백오피스 사용자 관리 기능을 처리하는 비즈니스 계층의 인터페이스입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>관리자에 의한 신규 계정 생성 및 비밀번호 암호화 처리</li>
 *   <li>사용자 계정 상태(활성/비활성) 전환 로직 수행</li>
 *   <li>필터링 조건을 적용한 사용자 목록 및 상세 데이터 조회</li>
 *   <li>상태 변경 작업에 대한 멱등성(Idempotency) 보장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminUserService -> Repository -> DB
 *
 * <p>
 * 부작용: DB의 사용자 계정 상태 필드 변경 및 신규 사용자 레코드 삽입
 */
public interface AdminUserService {

    /**
     * Creates a new user account (by admin, skipping email verification).
     * 
     * <p>
     * This method creates a new user account directly without email verification
     * process. Password is encrypted before saving.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Email must be unique</li>
     * <li>Password is encrypted using BCrypt</li>
     * <li>User is created as active (isActive = true)</li>
     * <li>User type is set to USER by default</li>
     * </ul>
     * 
     * @param request DTO containing email, username, and password
     * @return UserDetailDto containing created user information
     * @throws meetings.common.exception.ClientException if email already exists
     */
    UserDetailDto createUser(AdminUserCreateRequestDto request);

    /**
     * Suspends a user account (sets isActive to false).
     * 
     * <p>
     * This method receives a user ID and suspends the account by setting
     * isActive to false. If the account is already suspended, it is handled
     * idempotently (no error, just returns successfully).
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist</li>
     * <li>If already suspended, operation is idempotent (succeeds without
     * error)</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the user's isActive status is set to false</li>
     * </ul>
     * 
     * @param userId ID of the user to suspend (must not be null)
     * @throws meetings.common.exception.ClientException if user not found
     */
    void suspendAccount(Long userId);

    /**
     * Reactivates a user account (sets isActive to true).
     * 
     * <p>
     * This method receives a user ID and reactivates the account by setting
     * isActive to true. If the account is already active, it is handled
     * idempotently (no error, just returns successfully).
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist</li>
     * <li>If already active, operation is idempotent (succeeds without error)</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the user's isActive status is set to true</li>
     * </ul>
     * 
     * @param userId ID of the user to reactivate (must not be null)
     * @throws meetings.common.exception.ClientException if user not found
     */
    void reactivateAccount(Long userId);

    /**
     * Grants system administrator role to a target user.
     *
     * <p>
     * The actor must be an active administrator. Actors cannot change their own
     * administrator role through this operation.
     *
     * @param actorUserId  ID of the administrator performing the operation
     * @param targetUserId ID of the user receiving administrator privileges
     * @throws meetings.common.exception.ClientException if actor or target is not
     *                                                   valid for the operation
     */
    void grantAdminRole(Long actorUserId, Long targetUserId);

    /**
     * Revokes system administrator role from a target user.
     *
     * <p>
     * The actor must be an active administrator. Actors cannot revoke their own
     * administrator role, and the last active administrator cannot be demoted.
     *
     * @param actorUserId  ID of the administrator performing the operation
     * @param targetUserId ID of the administrator being demoted
     * @throws meetings.common.exception.ClientException if actor or target is not
     *                                                   valid for the operation
     */
    void revokeAdminRole(Long actorUserId, Long targetUserId);

    /**
     * Retrieves detailed information of a user for admin purposes.
     * 
     * <p>
     * This method retrieves comprehensive user profile information including
     * basic user info, timestamps, and agreement information. Unlike regular
     * user profile retrieval, this method allows admins to view inactive users
     * as well for administrative purposes.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist</li>
     * <li>Inactive users can also be retrieved (unlike regular user profile
     * retrieval)</li>
     * <li>UserAgreement is optional (may be null if not completed)</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * <p>
     * Difference from regular user profile retrieval:
     * <ul>
     * <li>Regular users cannot view inactive accounts (throws exception)</li>
     * <li>Admins can view both active and inactive accounts</li>
     * </ul>
     * 
     * @param userId ID of the user to retrieve (must not be null)
     * @return UserDetailDto containing detailed user profile information
     * @throws meetings.common.exception.ClientException if user not found
     */
    UserDetailDto getUserDetail(Long userId);

    /**
     * Retrieves a paginated list of users with filters for admin purposes.
     * 
     * <p>
     * This method retrieves a paginated list of users with support for filtering,
     * searching, and sorting.
     * All filters are optional and can be combined.
     * 
     * <p>
     * Filter parameters:
     * <ul>
     * <li>keyword: Searches in email and username fields (case-insensitive, partial
     * match)</li>
     * <li>type: Filters by user type (ADMIN, USER)</li>
     * <li>isActive: Filters by account activation status</li>
     * <li>createdAtFrom/createdAtTo: Filters by creation date range</li>
     * <li>updatedAtFrom/updatedAtTo: Filters by update date range</li>
     * </ul>
     * 
     * <p>
     * Sorting and pagination are handled by the Pageable parameter.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>All filters are optional (null values are ignored)</li>
     * <li>Filters are combined with AND logic</li>
     * <li>Keyword search uses OR logic between email and username</li>
     * <li>Date range filters support from-only, to-only, or both</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * @param keyword       Search keyword for email or username (optional, null to
     *                      ignore)
     * @param type          User type filter (optional, null to ignore)
     * @param isActive      Active status filter (optional, null to ignore)
     * @param createdAtFrom Creation date range start (optional, null to ignore)
     * @param createdAtTo   Creation date range end (optional, null to ignore)
     * @param updatedAtFrom Update date range start (optional, null to ignore)
     * @param updatedAtTo   Update date range end (optional, null to ignore)
     * @param pageable      Pageable object for pagination and sorting (must not be
     *                      null)
     * @return Page of UserDetailDto objects matching the filters
     */
    Page<UserDetailDto> listUsers(
            String keyword,
            UserType type,
            Boolean isActive,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            Pageable pageable);
}
