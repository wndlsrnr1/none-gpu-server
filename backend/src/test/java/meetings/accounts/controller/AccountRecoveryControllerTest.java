package meetings.accounts.controller;

import meetings.accounts.controller.model.FindIdRequest;
import meetings.accounts.controller.model.FindIdResponse;
import meetings.accounts.service.AccountRecoveryService;
import meetings.accounts.service.model.FindIdRequestDto;
import meetings.accounts.service.model.FindIdResultDto;
import meetings.common.controller.RestResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountRecoveryControllerTest {

    @Mock
    private AccountRecoveryService accountRecoveryService;

    @InjectMocks
    private AccountRecoveryController accountRecoveryController;

    private FindIdRequest request;

    @BeforeEach
    void setUp() {
        request = new FindIdRequest("tester@example.com", "010-1234-5678");
    }

    @Test
    void findIdDelegatesToServiceAndReturnsMaskedEmail() {
        FindIdResultDto resultDto = FindIdResultDto.builder()
                .maskedEmail("t****r@example.com")
                .build();
        when(accountRecoveryService.findId(argThat((FindIdRequestDto dto) ->
                "tester@example.com".equals(dto.getEmail())
                        && "010-1234-5678".equals(dto.getPhoneNumber()))))
                .thenReturn(resultDto);

        ResponseEntity<RestResponse<FindIdResponse>> response = accountRecoveryController.findId(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getMaskedEmail()).isEqualTo("t****r@example.com");
        verify(accountRecoveryService).findId(argThat((FindIdRequestDto dto) ->
                "tester@example.com".equals(dto.getEmail())
                        && "010-1234-5678".equals(dto.getPhoneNumber())));
    }
}
