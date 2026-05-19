package meetings.session.validator;

import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 세션 관련 비즈니스 규칙 검증을 담당하는 컴포넌트.
 *
 * <p>
 * 맥락: 세션에 대한 접근 권한(소유권)이나 상태 전이의 유효성을 검증하며, 서비스 계층에서 호출됨.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>요청 사용자의 활성 멤버십 조회</li>
 *   <li>사용자의 소속 회사와 세션의 소속 회사가 일치하는지 확인</li>
 *   <li>검증 실패 시 ClientException 발생</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> SessionValidator -> 검증 결과 반환 (성공 시 통과, 실패 시 예외)
 *
 * <p>
 * 부작용: 리포지토리(MembershipRepository)를 통한 읽기 전용 DB 조회 발생 가능
 *
 * Validator component for session-related business rules.
 * 
 * <p>
 * This class validates session-related business rules.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>Session ownership validation (active company membership matching)</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class SessionValidator {

    private final MembershipRepository membershipRepository;

    /**
     * Validates that the session belongs to the user's active company.
     * 
     * <p>
     * This method checks:
     * <ul>
     * <li>Session's company matches the user's active membership company</li>
     * </ul>
     * 
     * @param session Session to validate (must not be null)
     * @param userId  User ID to validate against (must not be null)
     * @throws ClientException if session does not belong to the user's company
     */
    public void validateSessionOwnership(Session session, Long userId) {
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));

        if (!session.getCompany().getId().equals(membership.getCompany().getId())) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Session company does not match user's company. sessionId=%s, userId=%s".formatted(
                            session.getId(), userId));
        }
    }
}
