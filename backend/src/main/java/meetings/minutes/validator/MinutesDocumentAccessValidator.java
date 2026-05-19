package meetings.minutes.validator;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.minutes.entity.Minutes;
import org.springframework.stereotype.Component;

/**
 * 회의록 문서 접근 권한을 회사 범위로 검증하는 컴포넌트다.
 *
 * <p>문서 생성/조회는 세션 생성자 본인만이 아니라 같은 회사의 활성 멤버십 사용자에게 허용한다.
 */
@Component
@RequiredArgsConstructor
public class MinutesDocumentAccessValidator {

    private final MembershipRepository membershipRepository;

    /**
     * 사용자와 회의록의 회사 소속 일치 여부를 검증한다.
     *
     * @param user 요청 사용자
     * @param minutes 대상 회의록
     */
    public void validateCompanyAccess(User user, Minutes minutes) {
        if (user == null || user.getId() == null) {
            throw new ClientException(ErrorCode.UNAUTHORIZED, "User context is required");
        }
        if (minutes == null || minutes.getSession() == null || minutes.getSession().getCompany() == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "minutes context is invalid");
        }

        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(user.getId())));

        Long userCompanyId = membership.getCompany().getId();
        Long minutesCompanyId = minutes.getSession().getCompany().getId();
        if (!minutesCompanyId.equals(userCompanyId)) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Minutes company does not match user's company. minutesId=%s, userId=%s"
                            .formatted(minutes.getId(), user.getId()));
        }
    }
}
