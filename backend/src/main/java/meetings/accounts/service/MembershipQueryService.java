package meetings.accounts.service;

import org.springframework.security.core.Authentication;

/**
 * 멤버십(membership) 조회용 쿼리 서비스 인터페이스.
 *
 * <p>인증 정보에서 회사 ID 추출 등 멤버십 관련 조회-only 연산을 정의합니다.
 */
public interface MembershipQueryService {

    /**
     * 인증된 사용자의 활성 멤버십에서 회사 ID를 추출하여 반환합니다.
     *
     * @param authentication 인증 객체 (null이 아니어야 하며, details에 user_id를 가진 JWT Claims가 있어야 함)
     * @return 회사 ID
     * @throws meetings.common.exception.ClientException 활성 멤버십이 없는 경우
     */
    Long getCompanyIdFromAuthentication(Authentication authentication);

    /**
     * 인증된 사용자의 활성 멤버십에서 회사 ID를 조회합니다.
     *
     * @param userId 사용자 ID
     * @return 회사 ID
     * @throws meetings.common.exception.ClientException 활성 멤버십이 없는 경우
     */
    Long getCompanyIdFromUser(Long userId);
}
