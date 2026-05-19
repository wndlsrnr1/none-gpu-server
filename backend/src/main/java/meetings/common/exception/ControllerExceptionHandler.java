package meetings.common.exception;

import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.data.repository.query.QueryCreationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import meetings.common.controller.RestResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * 컨트롤러에서 발생하는 모든 예외를 처리하는 전역 예외 처리기 / Global exception handler for all exceptions occurring in controllers.
 * 
 * <p>
 * 맥락: 애플리케이션 전역에서 발생하는 예외를 포착하여 일관된 JSON 응답 형식으로 변환합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>서비스 계층의 예외를 HTTP 응답으로 변환</li>
 *   <li>예외 유형별 적절한 HTTP 상태 코드 설정</li>
 *   <li>사용자 친화적인 메시지 제공 및 상세 로그 기록</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Exception -> ControllerExceptionHandler -> RestResponse -> Client
 *
 * <p>
 * 부작용: 모든 예외 상황을 가로채어 규격화된 응답으로 응답함
 * 
 * <p>
 * This class handles exceptions occurring throughout the application in a
 * consistent format.
 * 
 * <p>
 * Exception handling responsibilities:
 * <ul>
 * <li>Converts exceptions from the service layer to HTTP responses</li>
 * <li>Sets appropriate HTTP status codes based on exception type</li>
 * <li>Provides user-friendly messages to clients</li>
 * <li>Records detailed logs for developers</li>
 * </ul>
 * 
 * <p>
 * The {@code @RestControllerAdvice} annotation enables this class to handle
 * exceptions
 * from all controllers. When an exception occurs in a controller, the
 * appropriate method
 * of this class is automatically called.
 * 
 * <p>
 * Exception types handled:
 * <ul>
 * <li>{@link ClientException}: Client request errors</li>
 * <li>{@link ServerException}: Server internal errors</li>
 * <li>{@link MethodArgumentNotValidException}: Request data validation
 * failures</li>
 * <li>{@link MaxUploadSizeExceededException}: File upload size exceeds
 * maximum allowed size</li>
 * <li>{@link MissingServletRequestPartException}: Required multipart part is
 * missing</li>
 * <li>{@link PropertyReferenceException}: Invalid property reference in
 * queries</li>
 * <li>{@link NoResourceFoundException}: Resource not found</li>
 * <li>{@link InvalidDataAccessApiUsageException}: Invalid data access API
 * usage</li>
 * <li>{@link QueryCreationException}: Query creation errors</li>
 * <li>{@link MethodArgumentTypeMismatchException}: Type mismatch in request
 * parameters</li>
 * <li>{@link AccessDeniedException}: Authorization failures (403
 * Forbidden)</li>
 * <li>{@link AuthenticationException}: Authentication failures (401
 * Unauthorized)</li>
 * <li>{@link Exception}: All other exceptions (final safety net)</li>
 * </ul>
 */
@Slf4j
@RestControllerAdvice
public class ControllerExceptionHandler {

	/**
	 * Handles client exceptions.
	 * 
	 * <p>
	 * This method converts {@link ClientException} from the service layer
	 * to an HTTP response.
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response using the exception's error code</li>
	 * <li>Return response with HTTP status code corresponding to the error
	 * code</li>
	 * </ol>
	 * 
	 * <p>
	 * HTTP response:
	 * <ul>
	 * <li>Status code: Determined by the exception's error code (typically 400 Bad
	 * Request)</li>
	 * <li>Response body: Failure response containing the error code's client
	 * message</li>
	 * </ul>
	 * 
	 * @param exception Client exception to handle (must not be null)
	 * @return HTTP response containing error information
	 */
	@ExceptionHandler(ClientException.class)
	public ResponseEntity<RestResponse<Void>> handleServerException(
			ClientException exception) {
		log.warn("Client error occurred", exception);

		RestResponse<Void> response = RestResponse.fail(exception.getErrorCode());
		return ResponseEntity.status(exception.getErrorCode().getHttpStatus()).body(response);
	}

	/**
	 * Handles request data validation failure exceptions.
	 * 
	 * <p>
	 * This method handles {@link MethodArgumentNotValidException} that occurs
	 * when Spring's data validation fails.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Controller method parameter has {@code @Valid} annotation and</li>
	 * <li>Passed data violates Bean Validation rules</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * <p>
	 * Future improvements:
	 * <ul>
	 * <li>Send validation failure fields and messages to clients</li>
	 * </ul>
	 * 
	 * @param exception Validation failure exception to handle (must not be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<RestResponse<Void>> handleMethodArgumentNotValidException(
			MethodArgumentNotValidException exception) {
		log.warn("Client error occurred", exception);

		ErrorCode unknownExceptionErrorCode = ErrorCode.BAD_REQUEST;
		// TODO: Send invalid values and appropriate messages to client
		RestResponse<Void> response = RestResponse.fail(unknownExceptionErrorCode);
		return ResponseEntity.status(unknownExceptionErrorCode.getHttpStatus()).body(response);
	}

	/**
	 * Handles file upload size exceeded exceptions.
	 * 
	 * <p>
	 * This method handles {@link MaxUploadSizeExceededException} that occurs
	 * when the uploaded file size exceeds the maximum allowed size configured
	 * in Spring Boot multipart settings.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Uploaded file size exceeds spring.servlet.multipart.max-file-size</li>
	 * <li>Total request size exceeds spring.servlet.multipart.max-request-size</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with FILE_SIZE_EXCEEDED error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception File upload size exceeded exception to handle (must not be
	 *                  null)
	 * @return HTTP response containing error information (400 Bad Request with FILE_SIZE_EXCEEDED error code)
	 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<RestResponse<Void>> handleMaxUploadSizeExceededException(
			MaxUploadSizeExceededException exception) {
		log.warn("File upload size exceeded", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.FILE_SIZE_EXCEEDED);
		return ResponseEntity.status(ErrorCode.FILE_SIZE_EXCEEDED.getHttpStatus()).body(response);
	}

	/**
	 * Handles missing servlet request part exceptions.
	 * 
	 * <p>
	 * This method handles {@link MissingServletRequestPartException} that occurs
	 * when a required multipart part is missing from the request.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Required multipart file parameter is missing (e.g., {@code @RequestParam("audio")} but no audio part in request)</li>
	 * <li>Required multipart form field is missing</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception Missing servlet request part exception to handle (must not be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(MissingServletRequestPartException.class)
	public ResponseEntity<RestResponse<Void>> handleMissingServletRequestPartException(
			MissingServletRequestPartException exception) {
		log.warn("Required multipart part is missing", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.BAD_REQUEST);
		return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus()).body(response);
	}

	/**
	 * Handles property reference exceptions from Spring Data.
	 * 
	 * <p>
	 * This method handles {@link PropertyReferenceException} that occurs when
	 * invalid property names are used in queries, such as invalid sort field names.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Invalid sort field name in Pageable parameter (e.g.,
	 * sort=["string"])</li>
	 * <li>Invalid property name in query method</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception Property reference exception to handle (must not be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(PropertyReferenceException.class)
	public ResponseEntity<RestResponse<Void>> handlePropertyReferenceException(
			PropertyReferenceException exception) {
		log.warn("Invalid property reference in request", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.BAD_REQUEST);
		return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus()).body(response);
	}

	/**
	 * Handles resource not found exceptions.
	 * 
	 * <p>
	 * This method handles {@link NoResourceFoundException} that occurs when
	 * requesting non-existent static resources.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Requesting non-existent static resources (e.g., .well-known files)</li>
	 * <li>Browser auto-requests for development tools</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with NOT_FOUND error code</li>
	 * <li>Return response with 404 Not Found status code</li>
	 * </ol>
	 * 
	 * @param exception Resource not found exception to handle (must not be null)
	 * @return HTTP response containing error information (404 Not Found)
	 */
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<RestResponse<Void>> handleNoResourceFoundException(
			NoResourceFoundException exception) {
		log.warn("Resource not found", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.NOT_FOUND);
		return ResponseEntity.status(ErrorCode.NOT_FOUND.getHttpStatus()).body(response);
	}

	/**
	 * Handles invalid data access API usage exceptions.
	 * 
	 * <p>
	 * This method handles {@link InvalidDataAccessApiUsageException} that occurs
	 * when invalid data access API is used.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Invalid query method usage</li>
	 * <li>Invalid repository method parameters</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception Invalid data access API usage exception to handle (must not
	 *                  be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(InvalidDataAccessApiUsageException.class)
	public ResponseEntity<RestResponse<Void>> handleInvalidDataAccessApiUsageException(
			InvalidDataAccessApiUsageException exception) {
		log.warn("Invalid data access API usage", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.BAD_REQUEST);
		return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus()).body(response);
	}

	/**
	 * Handles query creation exceptions.
	 * 
	 * <p>
	 * This method handles {@link QueryCreationException} that occurs when
	 * invalid queries are created.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Invalid query method name</li>
	 * <li>Invalid query syntax</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception Query creation exception to handle (must not be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(QueryCreationException.class)
	public ResponseEntity<RestResponse<Void>> handleQueryCreationException(
			QueryCreationException exception) {
		log.warn("Query creation error", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.BAD_REQUEST);
		return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus()).body(response);
	}

	/**
	 * Handles method argument type mismatch exceptions.
	 * 
	 * <p>
	 * This method handles {@link MethodArgumentTypeMismatchException} that occurs
	 * when request parameter type does not match the expected type.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Passing String value for Long parameter</li>
	 * <li>Invalid enum value</li>
	 * <li>Invalid date format</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with BAD_REQUEST error code</li>
	 * <li>Return response with 400 Bad Request status code</li>
	 * </ol>
	 * 
	 * @param exception Type mismatch exception to handle (must not be null)
	 * @return HTTP response containing error information (400 Bad Request)
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<RestResponse<Void>> handleMethodArgumentTypeMismatchException(
			MethodArgumentTypeMismatchException exception) {
		log.warn("Type mismatch in request parameter", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.BAD_REQUEST);
		return ResponseEntity.status(ErrorCode.BAD_REQUEST.getHttpStatus()).body(response);
	}

	/**
	 * Handles access denied exceptions from Spring Security.
	 * 
	 * <p>
	 * This method handles {@link AccessDeniedException} that occurs when
	 * a user is authenticated but lacks the required permissions to access
	 * a resource.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>{@code @PreAuthorize} annotation fails due to insufficient
	 * permissions</li>
	 * <li>User is authenticated but does not have required role or authority</li>
	 * <li>Access attempts to forbidden resources</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with FORBIDDEN error code</li>
	 * <li>Return response with 403 Forbidden status code</li>
	 * </ol>
	 * 
	 * @param exception Access denied exception to handle (must not be null)
	 * @return HTTP response containing error information (403 Forbidden)
	 */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<RestResponse<Void>> handleAccessDeniedException(
			AccessDeniedException exception) {
		log.warn("Access denied", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.FORBIDDEN);
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
	}

	/**
	 * Handles authentication exceptions from Spring Security.
	 * 
	 * <p>
	 * This method handles {@link AuthenticationException} that occurs when
	 * authentication fails, such as when a token is missing or invalid.
	 * 
	 * <p>
	 * Occurrence scenarios:
	 * <ul>
	 * <li>Authentication token is missing from request</li>
	 * <li>Authentication token is invalid or expired</li>
	 * <li>{@code @PreAuthorize("isAuthenticated()")} fails because user is not
	 * authenticated</li>
	 * </ul>
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at warning level</li>
	 * <li>Create failure response with UNAUTHORIZED error code</li>
	 * <li>Return response with 401 Unauthorized status code</li>
	 * </ol>
	 * 
	 * @param exception Authentication exception to handle (must not be null)
	 * @return HTTP response containing error information (401 Unauthorized)
	 */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<RestResponse<Void>> handleAuthenticationException(
			AuthenticationException exception) {
		log.warn("Authentication failed", exception);

		RestResponse<Void> response = RestResponse.fail(ErrorCode.UNAUTHORIZED);
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
	}

	/**
	 * Handles server exceptions.
	 * 
	 * <p>
	 * This method converts {@link ServerException} from the service layer
	 * to an HTTP response.
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at error level (important as it's a server
	 * error)</li>
	 * <li>Create failure response using the exception's error code</li>
	 * <li>Return response with HTTP status code corresponding to the error
	 * code</li>
	 * </ol>
	 * 
	 * <p>
	 * HTTP response:
	 * <ul>
	 * <li>Status code: Determined by the exception's error code (typically 500
	 * Internal Server Error)</li>
	 * <li>Response body: Failure response containing the error code's client
	 * message</li>
	 * </ul>
	 * 
	 * @param exception Server exception to handle (must not be null)
	 * @return HTTP response containing error information
	 */
	@ExceptionHandler(ServerException.class)
	public ResponseEntity<RestResponse<Void>> handleServerException(
			ServerException exception) {
		log.error("Internal server error occurred", exception);

		RestResponse<Void> response = RestResponse.fail(exception.getErrorCode());
		return ResponseEntity.status(exception.getErrorCode().getHttpStatus()).body(response);
	}

	/**
	 * Final safety net that handles all unhandled exceptions.
	 * 
	 * <p>
	 * This method handles all exceptions that the above handlers could not process.
	 * Ensures that the application does not crash when unexpected exceptions occur.
	 * 
	 * <p>
	 * Processing steps:
	 * <ol>
	 * <li>Log exception information at error level</li>
	 * <li>Create failure response with INTERNAL_SERVER_ERROR error code</li>
	 * <li>Return response with 500 Internal Server Error status code</li>
	 * </ol>
	 * 
	 * <p>
	 * Notes:
	 * <ul>
	 * <li>This method handles all exceptions and is executed last</li>
	 * <li>If a handler for a specific exception type exists, that handler takes
	 * precedence</li>
	 * </ul>
	 * 
	 * @param exception Exception to handle (must not be null)
	 * @return HTTP response containing error information (500 Internal Server
	 *         Error)
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<RestResponse<Void>> handleServerException(
			Exception exception) {
		log.error("Unknown error occurred", exception);

		ErrorCode unknownExceptionErrorCode = ErrorCode.INTERNAL_SERVER_ERROR;
		RestResponse<Void> response = RestResponse.fail(unknownExceptionErrorCode);
		return ResponseEntity.status(unknownExceptionErrorCode.getHttpStatus()).body(response);
	}
}
