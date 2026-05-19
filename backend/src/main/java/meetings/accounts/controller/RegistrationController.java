package meetings.accounts.controller;

import meetings.common.controller.RestResponse;
import meetings.accounts.controller.model.SignupCompleteRequest;
import meetings.accounts.controller.model.SignupEmailRequestRequest;
import meetings.accounts.controller.model.SignupEmailVerifyRequest;
import meetings.accounts.controller.model.SignupResponse;
import meetings.accounts.entity.User;
import meetings.accounts.service.RegistrationService;
import meetings.accounts.service.model.SignupCompleteRequestDto;
import meetings.accounts.service.model.UserDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원가입 관련 엔드포인트를 제공하는 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 사용자가 시스템에 접근하기 위한 첫 단계인 회원가입 프로세스(이메일 인증 요청, 인증 코드 확인, 가입 완료)를 처리한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 요청 수신 및 파라미터 추출</li>
 *   <li>비즈니스 로직 처리를 서비스 계층({@link RegistrationService})으로 위임</li>
 *   <li>서비스 처리 결과를 HTTP 응답 형식으로 변환 및 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> Controller -> RegistrationService -> Repository -> User/Company/Membership 생성
 *
 * <p>
 * 부작용: 회원가입 완료 시 사용자, 회사, 멤버십 정보가 DB에 생성되며, UserSignedUpEvent가 발행된다.
 *
 * REST API controller for registration-related endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for processing user registration.
 * 
 * <p>
 * Controller responsibilities:
 * <ul>
 * <li>Receiving HTTP requests and extracting parameters</li>
 * <li>Delegating business logic processing to the service layer</li>
 * <li>Converting service results to HTTP response format</li>
 * </ul>
 * 
 * <p>
 * This controller does not contain business logic and only handles HTTP
 * request/response processing.
 * All business logic is processed through the {@link RegistrationService}
 * interface.
 */
@RestController
@RequestMapping("/api/v1/registration")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class RegistrationController {

	private final RegistrationService registrationService;

	/**
	 * 이메일 인증 코드를 요청한다.
	 *
	 * <p>
	 * 맥락: 사용자가 회원가입을 위해 이메일 주소를 입력하고 인증 번호 발송을 요청할 때 호출된다.
	 *
	 * <p>
	 * 데이터 흐름: Email -> RegistrationService -> EmailVerification 생성 -> EmailService를 통한 메일 발송
	 *
	 * Requests an email verification code.
	 * 
	 * <p>
	 * This method handles POST requests, receives an email address,
	 * generates a 6-digit verification code, and sends it via email.
	 * 
	 * <p>
	 * HTTP request example:
	 * 
	 * <pre>{@code
	 * POST /api/v1/registration/email-verification/request
	 * {
	 *   "email": "user@example.com"
	 * }
	 * }</pre>
	 * 
	 * <p>
	 * Success response: 204 No Content
	 * 
	 * @param request Email verification code request DTO (must not be null)
	 * @return Success response (204 No Content)
	 */
	@PostMapping("/email-verification/request")
	@Operation(
		summary = "이메일 인증 코드 요청 / Request email verification code",
		description = "이메일 주소를 받아 6자리 인증 코드를 생성하고 이메일로 전송합니다. / Receives an email address, generates a 6-digit verification code, and sends it via email."
	)
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "요청 성공 / Request successful"),
		@ApiResponse(responseCode = "400", description = "잘못된 이메일 형식 또는 유효성 검사 실패 / Invalid email format or validation error")
	})
	public ResponseEntity<RestResponse<Void>> requestEmailVerification(
			@Valid @RequestBody SignupEmailRequestRequest request) {
		registrationService.requestEmailVerification(request.getEmail());
		return ResponseEntity.status(HttpStatus.NO_CONTENT)
				.body(RestResponse.success());
	}

	/**
	 * 이메일 인증 코드를 확인한다.
	 *
	 * <p>
	 * 맥락: 사용자가 이메일로 받은 6자리 인증 코드를 입력하여 이메일 소유권을 증명할 때 호출된다.
	 *
	 * <p>
	 * 데이터 흐름: Email, Code -> RegistrationService -> EmailVerification 상태 확인 및 사용 완료 처리
	 *
	 * Verifies an email verification code.
	 * 
	 * <p>
	 * This method handles POST requests, receives email and verification code,
	 * and checks if the verification code is valid.
	 * 
	 * <p>
	 * HTTP request example:
	 * 
	 * <pre>{@code
	 * POST /api/v1/registration/email-verification/verify
	 * {
	 *   "email": "user@example.com",
	 *   "code": "123456"
	 * }
	 * }</pre>
	 * 
	 * <p>
	 * Success response: 204 No Content
	 * 
	 * @param request Email verification code verification request DTO (must not be
	 *                null)
	 * @return Success response (204 No Content)
	 */
	@PostMapping("/email-verification/verify")
	@Operation(
		summary = "이메일 인증 코드 확인 / Verify email verification code",
		description = "이메일과 인증 코드를 받아 인증 코드가 유효한지 확인합니다. / Receives email and verification code, and checks if the verification code is valid."
	)
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "인증 성공 / Verification successful"),
		@ApiResponse(responseCode = "400", description = "잘못된 인증 코드 또는 유효성 검사 실패 / Invalid verification code or validation error")
	})
	public ResponseEntity<RestResponse<Void>> verifyEmailCode(
			@Valid @RequestBody SignupEmailVerifyRequest request) {
		registrationService.verifyEmailCode(request.getEmail(), request.getCode());
		return ResponseEntity.status(HttpStatus.NO_CONTENT)
				.body(RestResponse.success());
	}

	/**
	 * 회원가입을 완료 처리한다.
	 *
	 * <p>
	 * 맥락: 이메일 인증이 완료된 사용자가 비밀번호와 이름을 입력하고 약관에 동의하여 계정 생성을 최종 요청할 때 호출된다.
	 *
	 * <p>
	 * 데이터 흐름: Signup 데이터 -> RegistrationService -> UserValidator 검증 -> User/Company/Membership 엔티티 생성 및 저장 -> SignupResponse 반환
	 *
	 * Completes user registration.
	 * 
	 * <p>
	 * This method handles POST requests, receives registration information,
	 * and creates a user account.
	 * 
	 * <p>
	 * HTTP request example:
	 * 
	 * <pre>{@code
	 * POST /api/v1/registration/signup
	 * {
	 *   "email": "user@example.com",
	 *   "password": "password123",
	 *   "name": "John Doe",
	 *   "termsOfService": true,
	 *   "privacyPolicy": true,
	 *   "over14": true,
	 *   "marketingOptIn": false
	 * }
	 * }</pre>
	 * 
	 * <p>
	 * Success response: 201 Created
	 * 
	 * @param request Signup completion request DTO (must not be null)
	 * @return Response containing created user information (201 Created)
	 */
	@PostMapping("/signup")
	@Operation(
		summary = "회원가입 완료 / Complete user registration",
		description = "회원가입 정보를 받아 사용자 계정을 생성합니다. 이메일 인증이 완료된 상태여야 합니다. / Receives registration information and creates a user account. Email verification must be completed."
	)
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "회원가입 성공 / Registration successful"),
		@ApiResponse(responseCode = "400", description = "잘못된 요청, 유효성 검사 실패, 또는 이메일 인증 미완료 / Invalid request, validation error, or email verification not completed"),
		@ApiResponse(responseCode = "409", description = "이미 존재하는 이메일 / Email already exists")
	})
	public ResponseEntity<RestResponse<SignupResponse>> completeSignup(
			@Valid @RequestBody SignupCompleteRequest request) {
                SignupCompleteRequestDto requestDto = request.toDto();
                User user = registrationService.completeSignup(requestDto);
                UserDto userDto = UserDto.of(user);
                SignupResponse response = SignupResponse.of(userDto);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(RestResponse.success(response));
        }
}
