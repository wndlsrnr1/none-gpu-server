package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;

/**
 * {@link MembershipQueryService} 구현체.
 *
 * <p>JWT Claims에서 user_id를 꺼내 활성(ACTIVE) 멤버십을 조회한 뒤, 해당 멤버십의 회사 ID를 반환합니다.
 * 활성 멤버십이 없으면 ClientException(UNAUTHORIZED)을 던집니다.
 */
@Service
@RequiredArgsConstructor
public class MembershipQueryServiceImpl implements MembershipQueryService {

    private final MembershipRepository membershipRepository;

    /**
     * 인증에서 user_id를 추출하고, 해당 사용자의 활성 멤버십의 회사 ID를 반환합니다.
     *
     * @param authentication 인증 객체 (details에 JWT Claims, user_id 필요)
     * @return 회사 ID
     * @throws meetings.common.exception.ClientException 활성 멤버십이 없을 때 (ErrorCode.UNAUTHORIZED)
     */
    @Override
    @Transactional(readOnly = true)
    public Long getCompanyIdFromAuthentication(Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        return getCompanyIdFromUser(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Long getCompanyIdFromUser(Long userId) {
        return membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)))
                .getCompany()
                .getId();
    }
}
