package meetings.accounts.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.controller.model.FindIdRequest;
import meetings.accounts.controller.model.FindIdResponse;
import meetings.accounts.service.AccountRecoveryService;
import meetings.accounts.service.model.FindIdResultDto;
import meetings.common.controller.RestResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class AccountRecoveryController {

    private final AccountRecoveryService accountRecoveryService;

    @PostMapping("/find-id")
    @Operation(
            summary = "아이디 찾기 / Find login ID",
            description = "이메일과 휴대폰 번호가 모두 일치하면 마스킹된 로그인 이메일을 반환합니다. / Returns a masked login email when email and phone number match."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "아이디 찾기 성공 / Find ID successful"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
            @ApiResponse(responseCode = "404", description = "일치하는 계정 없음 / Matching account not found")
    })
    public ResponseEntity<RestResponse<FindIdResponse>> findId(
            @Valid @RequestBody FindIdRequest request) {
        FindIdResultDto resultDto = accountRecoveryService.findId(request.toDto());
        FindIdResponse response = FindIdResponse.of(resultDto);
        return ResponseEntity.status(HttpStatus.OK).body(RestResponse.success(response));
    }
}
