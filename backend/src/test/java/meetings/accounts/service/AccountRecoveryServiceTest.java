package meetings.accounts.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.FindIdRequestDto;
import meetings.accounts.service.model.FindIdResultDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountRecoveryServiceTest {

    @Mock
    private UserRepository userRepository;

    private AccountRecoveryService accountRecoveryService;

    @BeforeEach
    void setUp() {
        accountRecoveryService = new AccountRecoveryServiceImpl(userRepository);
    }

    @Test
    void findIdReturnsMaskedEmailWhenEmailAndPhoneNumberMatch() {
        String email = "tester@example.com";
        User user = User.builder()
                .email(email)
                .username("Tester")
                .password("encoded")
                .phoneNumber("010-1234-5678")
                .type(UserType.USER)
                .isActive(true)
                .build();
        FindIdRequestDto requestDto = FindIdRequestDto.builder()
                .email("TESTER@example.com")
                .phoneNumber("01012345678")
                .build();

        when(userRepository.findByEmailIgnoreCase("TESTER@example.com")).thenReturn(Optional.of(user));

        FindIdResultDto resultDto = accountRecoveryService.findId(requestDto);

        assertThat(resultDto.getMaskedEmail()).isEqualTo("t****r@example.com");
        verify(userRepository).findByEmailIgnoreCase("TESTER@example.com");
    }

    @Test
    void findIdAcceptsPhoneNumberWithDifferentSeparators() {
        String email = "ab@example.com";
        User user = User.builder()
                .email(email)
                .username("Tester")
                .password("encoded")
                .phoneNumber("010 1234 5678")
                .type(UserType.USER)
                .isActive(true)
                .build();
        FindIdRequestDto requestDto = FindIdRequestDto.builder()
                .email(email)
                .phoneNumber("010-1234-5678")
                .build();

        when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));

        FindIdResultDto resultDto = accountRecoveryService.findId(requestDto);

        assertThat(resultDto.getMaskedEmail()).isEqualTo("a*@example.com");
    }

    @Test
    void findIdFailsWithSameErrorWhenEmailDoesNotExist() {
        FindIdRequestDto requestDto = FindIdRequestDto.builder()
                .email("missing@example.com")
                .phoneNumber("010-1234-5678")
                .build();

        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountRecoveryService.findId(requestDto))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void findIdFailsWithSameErrorWhenPhoneNumberDoesNotMatch() {
        User user = User.builder()
                .email("tester@example.com")
                .username("Tester")
                .password("encoded")
                .phoneNumber("010-1234-5678")
                .type(UserType.USER)
                .isActive(true)
                .build();
        FindIdRequestDto requestDto = FindIdRequestDto.builder()
                .email("tester@example.com")
                .phoneNumber("010-9999-9999")
                .build();

        when(userRepository.findByEmailIgnoreCase("tester@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> accountRecoveryService.findId(requestDto))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void findIdFailsWithSameErrorWhenAccountIsInactive() {
        User user = User.builder()
                .email("tester@example.com")
                .username("Tester")
                .password("encoded")
                .phoneNumber("010-1234-5678")
                .type(UserType.USER)
                .isActive(false)
                .build();
        FindIdRequestDto requestDto = FindIdRequestDto.builder()
                .email("tester@example.com")
                .phoneNumber("010-1234-5678")
                .build();

        when(userRepository.findByEmailIgnoreCase("tester@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> accountRecoveryService.findId(requestDto))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }
}
