package meetings.session.validator;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionValidatorTest {

    @Mock
    private MembershipRepository membershipRepository;

    @InjectMocks
    private SessionValidator sessionValidator;

    @Test
    @DisplayName("Session company access: 같은 회사의 다른 사용자는 세션에 접근할 수 있다")
    void validateSessionOwnership_AllowsDifferentCreatorInSameCompany() {
        Company company = createCompany(100L);
        User creator = createUser(1L);
        Session session = createSession(10L, company, creator);
        User requester = createUser(2L);
        Membership membership = createMembership(requester, company);

        when(membershipRepository.findFirstByUserIdAndStatus(2L, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        assertThatCode(() -> sessionValidator.validateSessionOwnership(session, 2L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Session company access: 다른 회사 사용자는 세션에 접근할 수 없다")
    void validateSessionOwnership_RejectsDifferentCompany() {
        Company ownerCompany = createCompany(100L);
        Company requesterCompany = createCompany(200L);
        User creator = createUser(1L);
        User requester = createUser(2L);
        Session session = createSession(10L, ownerCompany, creator);
        Membership membership = createMembership(requester, requesterCompany);

        when(membershipRepository.findFirstByUserIdAndStatus(2L, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        ClientException exception = assertThrows(ClientException.class,
                () -> sessionValidator.validateSessionOwnership(session, 2L));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
    }

    private Company createCompany(Long id) {
        Company company = Company.builder().name("company-%d".formatted(id)).build();
        company.setId(id);
        return company;
    }

    private User createUser(Long id) {
        User user = User.builder().email("user%d@example.com".formatted(id)).username("user%d".formatted(id)).build();
        user.setId(id);
        return user;
    }

    private Session createSession(Long id, Company company, User creator) {
        Session session = Session.builder()
                .company(company)
                .createdBy(creator)
                .build();
        session.setId(id);
        return session;
    }

    private Membership createMembership(User user, Company company) {
        return Membership.builder()
                .user(user)
                .company(company)
                .role(MembershipRole.COMPANY_USER)
                .status(MembershipStatus.ACTIVE)
                .build();
    }
}
