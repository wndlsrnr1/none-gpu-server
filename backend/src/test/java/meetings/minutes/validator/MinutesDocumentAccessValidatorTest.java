package meetings.minutes.validator;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.minutes.entity.Minutes;
import meetings.session.entity.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesDocumentAccessValidatorTest {

    @Mock
    private MembershipRepository membershipRepository;

    private MinutesDocumentAccessValidator validator;

    private User user;
    private Minutes minutes;

    @BeforeEach
    void setUp() {
        validator = new MinutesDocumentAccessValidator(membershipRepository);

        user = User.builder()
                .email("tester@company.com")
                .username("tester")
                .password("pw")
                .build();
        user.setId(1L);

        Company company = Company.builder().name("ACME").build();
        company.setId(10L);

        Session session = Session.builder()
                .company(company)
                .createdBy(user)
                .build();
        session.setId(20L);

        minutes = Minutes.builder()
                .session(session)
                .createdBy(user)
                .title("minutes")
                .build();
        minutes.setId(30L);
    }

    @Test
    @DisplayName("같은 회사 활성 멤버십이면 접근을 허용한다")
    void validateCompanyAccess_allowsSameCompany() {
        Membership membership = Membership.builder().build();
        Company company = Company.builder().name("ACME").build();
        company.setId(10L);
        membership.setCompany(company);

        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        assertDoesNotThrow(() -> validator.validateCompanyAccess(user, minutes));
    }

    @Test
    @DisplayName("활성 멤버십이 없으면 UNAUTHORIZED를 던진다")
    void validateCompanyAccess_throwsUnauthorizedWhenNoMembership() {
        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.empty());

        ClientException exception = assertThrows(ClientException.class,
                () -> validator.validateCompanyAccess(user, minutes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    @DisplayName("다른 회사 멤버십이면 FORBIDDEN을 던진다")
    void validateCompanyAccess_throwsForbiddenWhenDifferentCompany() {
        Membership membership = Membership.builder().build();
        Company differentCompany = Company.builder().name("OTHER").build();
        differentCompany.setId(999L);
        membership.setCompany(differentCompany);

        when(membershipRepository.findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        ClientException exception = assertThrows(ClientException.class,
                () -> validator.validateCompanyAccess(user, minutes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
    }
}
