package meetings.accounts.service;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link MembershipQueryServiceImpl} 단위 테스트.
 *
 * <p>
 * 인증에서 회사 ID 추출: 활성 멤버십 존재 시 반환, 없을 때 ClientException(UNAUTHORIZED) 발생을 검증합니다.
 */
@DisplayName("MembershipQueryService Tests")
@ExtendWith(MockitoExtension.class)
class MembershipQueryServiceImplTest {

    @Mock
    private MembershipRepository membershipRepository;

    @InjectMocks
    private MembershipQueryServiceImpl membershipQueryService;

    /**
     * 활성 멤버십이 있으면 해당 멤버십의 회사 ID를 반환하는지 검증합니다.
     */
    @Test
    @DisplayName("getCompanyIdFromAuthentication: returns companyId when active membership exists")
    void getCompanyIdFromAuthentication_Success() {
        Long userId = 1L;
        Long companyId = 10L;
        Authentication authentication = mock(Authentication.class);
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);
        when(authentication.getDetails()).thenReturn(claims);

        Membership membership = mock(Membership.class);
        Company company = mock(Company.class);
        when(company.getId()).thenReturn(companyId);
        when(membership.getCompany()).thenReturn(company);
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        Long result = membershipQueryService.getCompanyIdFromAuthentication(authentication);

        assertThat(result).isEqualTo(companyId);
    }

    /**
     * 활성 멤버십이 없으면 ClientException(UNAUTHORIZED)이 발생하는지 검증합니다.
     */
    @Test
    @DisplayName("getCompanyIdFromAuthentication: throws when no active membership")
    void getCompanyIdFromAuthentication_NoActiveMembership() {
        Long userId = 1L;
        Authentication authentication = mock(Authentication.class);
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);
        when(authentication.getDetails()).thenReturn(claims);
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.empty());

        ClientException ex = assertThrows(ClientException.class,
                () -> membershipQueryService.getCompanyIdFromAuthentication(authentication));

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
        assertThat(ex.getMessage()).contains("User does not have an active membership");
    }
}
