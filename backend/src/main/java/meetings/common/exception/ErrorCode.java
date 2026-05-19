package meetings.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 애플리케이션에서 사용하는 에러 코드를 정의하는 열거형 / Enum defining error codes used in the application.
 * 
 * <p>
 * 맥락: 시스템 전반에서 발생하는 예외 상황에 대한 에러 코드와 메시지, HTTP 상태 코드를 중앙 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>에러 유형의 명확한 분류</li>
 *   <li>사용자 친화적인 에러 메시지 제공</li>
 *   <li>적절한 HTTP 상태 코드 결정</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: CommonException -> ErrorCode -> RestResponse
 *
 * <p>
 * 부작용: 없음 (읽기 전용 에러 정의)
 * 
 * <p>
 * This enum centrally manages error codes for all exception scenarios.
 * Each error code includes a message to display to clients and an HTTP status
 * code.
 * 
 * <p>
 * Error code responsibilities:
 * <ul>
 * <li>Clearly categorizes error types</li>
 * <li>Provides user-friendly messages for clients</li>
 * <li>Determines appropriate HTTP status codes</li>
 * </ul>
 * 
 * <p>
 * Usage:
 * <ul>
 * <li>Specify an appropriate error code when throwing exceptions in the service
 * layer</li>
 * <li>Example:
 * {@code throw new ClientException(ErrorCode.BAD_REQUEST, "Duplicate bookmark");}</li>
 * <li>Exception handlers generate HTTP responses based on error codes</li>
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	/**
	 * Error code representing a bad request.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Missing required parameters</li>
	 * <li>Invalid data format</li>
	 * <li>Business rule violations</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	BAD_REQUEST("잘못 입력하셨습니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code representing password rule violations.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Password length below minimum</li>
	 * <li>Missing required characters</li>
	 * <li>Password policy violations</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	INVALID_PASSWORD("비밀번호 규칙을 확인하세요.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code representing internal server errors.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Database errors</li>
	 * <li>External API call failures</li>
	 * <li>Unexpected system errors</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 500 Internal Server Error
	 */
	INTERNAL_SERVER_ERROR("작업 중 에러가 발생했습니다", HttpStatus.INTERNAL_SERVER_ERROR),

	/**
	 * Error code representing authentication failures.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Authentication token is missing</li>
	 * <li>Authentication token is invalid or expired</li>
	 * <li>User is not authenticated</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 401 Unauthorized
	 */
	UNAUTHORIZED("인증이 필요합니다.", HttpStatus.UNAUTHORIZED),

	/**
	 * Error code representing authorization failures.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>User is authenticated but lacks required permissions</li>
	 * <li>Access attempts to forbidden resources</li>
	 * <li>Insufficient role or authority</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 403 Forbidden
	 */
	FORBIDDEN("접근 권한이 없습니다.", HttpStatus.FORBIDDEN),

	/**
	 * Error code indicating that email verification is not completed.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Email verification not completed during registration</li>
	 * <li>Email verification code validation not completed</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	EMAIL_NOT_VERIFIED("이메일 인증을 완료해주세요.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code representing invalid or expired verification codes.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Email verification code does not match</li>
	 * <li>Email verification code has expired</li>
	 * <li>Attempting to reuse an already used verification code</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	INVALID_VERIFICATION_CODE("잘못된 인증번호이거나 만료되었습니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code representing an already registered email.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Attempting to register with an already registered email during
	 * signup</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 409 Conflict
	 */
	EMAIL_ALREADY_REGISTERED("이미 등록된 이메일입니다.", HttpStatus.CONFLICT),

	/**
	 * Error code indicating that required agreements are not accepted.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Required agreements (terms of service, privacy policy, age 14+) not
	 * accepted during registration</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	REQUIRED_AGREEMENTS_NOT_ACCEPTED("필수 약관에 동의해주세요.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code indicating that the account cannot be found.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Attempting to delete a non-existent account</li>
	 * <li>User ID does not exist in the database</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 404 Not Found
	 */
	ACCOUNT_NOT_FOUND("계정을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

	/**
	 * Error code indicating that the account cannot be deleted.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Account has active subscriptions or orders</li>
	 * <li>Account has pending transactions</li>
	 * <li>Business rules prevent account deletion</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 403 Forbidden
	 */
	ACCOUNT_CANNOT_BE_DELETED("계정을 삭제할 수 없습니다.", HttpStatus.FORBIDDEN),

	/**
	 * Error code indicating that a resource cannot be found.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Requesting non-existent static resources</li>
	 * <li>Invalid URL paths</li>
	 * <li>Resource has been deleted or moved</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 404 Not Found
	 */
	NOT_FOUND("요청한 리소스를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

	/**
	 * Error code representing a duplicate template name.
	 * 
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Attempting to create a template with a name that already exists in the
	 * same company/department scope</li>
	 * </ul>
	 * 
	 * <p>
	 * HTTP status code: 409 Conflict
	 */
	TEMPLATE_NAME_DUPLICATE("템플릿 이름이 이미 존재합니다.", HttpStatus.CONFLICT),

	/**
	 * Error code representing a duplicate template category name in the same company.
	 *
	 * <p>
	 * HTTP status code: 409 Conflict
	 */
	TEMPLATE_CATEGORY_NAME_DUPLICATE("템플릿 카테고리 이름이 이미 존재합니다.", HttpStatus.CONFLICT),

	/**
	 * Error code indicating deletion is blocked because at least one template must remain.
	 *
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>Attempting to delete the last remaining template in a company scope</li>
	 * </ul>
	 *
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	TEMPLATE_LAST_DELETION_FORBIDDEN("하나 이상의 템플릿은 반드시 남아 있어야 합니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code indicating that the payment cannot be found.
	 * 
	 * <p>
	 * HTTP status code: 404 Not Found
	 */
	PAYMENT_NOT_FOUND("결제 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

	/**
	 * Error code indicating that the payment has already been processed.
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	PAYMENT_ALREADY_PROCESSED("이미 처리된 결제입니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code indicating that the payment failed.
	 * 
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	PAYMENT_FAILED("결제 처리에 실패했습니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code indicating insufficient balance in wallet.
	 *
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>User attempts to use credit but has insufficient balance</li>
	 * <li>User attempts to use storage but has insufficient capacity</li>
	 * </ul>
	 *
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	INSUFFICIENT_BALANCE("잔액이 부족합니다.", HttpStatus.BAD_REQUEST),

	/**
	 * Error code indicating that a notice cannot be found or is not visible to the requester.
	 *
	 * <p>
	 * HTTP status code: 404 Not Found
	 */
	NOTICE_NOT_FOUND("공지 내용을 찾지 못했습니다.", HttpStatus.NOT_FOUND),

	/**
	 * Error code indicating that a notice category cannot be found.
	 *
	 * <p>
	 * HTTP status code: 404 Not Found
	 */
	NOTICE_CATEGORY_NOT_FOUND("공지 카테고리를 찾지 못했습니다.", HttpStatus.NOT_FOUND),

	/**
	 * Error code indicating that a notice category code or label already exists.
	 *
	 * <p>
	 * HTTP status code: 409 Conflict
	 */
	NOTICE_CATEGORY_DUPLICATE("공지 카테고리가 이미 존재합니다.", HttpStatus.CONFLICT),

	/**
	 * Error code indicating that the uploaded file size exceeds the maximum allowed limit.
	 *
	 * <p>
	 * Usage scenarios:
	 * <ul>
	 * <li>User attempts to upload a file larger than 10MB</li>
	 * <li>File size validation fails during upload processing</li>
	 * </ul>
	 *
	 * <p>
	 * HTTP status code: 400 Bad Request
	 */
	FILE_SIZE_EXCEEDED("파일 크기가 제한을 초과했습니다. 최대 10MB까지 업로드 가능합니다.", HttpStatus.BAD_REQUEST);

	/** User-friendly message to display to clients. */
	private final String clientMessage;

	/** HTTP status code corresponding to this error code. */
	private final HttpStatus httpStatus;
}
