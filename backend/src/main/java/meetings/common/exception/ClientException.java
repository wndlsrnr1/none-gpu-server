package meetings.common.exception;

/**
 * 클라이언트 요청 오류를 나타내는 예외 클래스 / Exception class representing client request errors.
 * 
 * <p>
 * 맥락: 클라이언트(API 사용자)의 잘못된 요청으로 인해 발생하며, 주로 서비스 계층에서 검증 실패 시 던져집니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>잘못된 요청 파라미터 처리</li>
 *   <li>비즈니스 규칙 위반 상황 표현</li>
 *   <li>존재하지 않는 리소스 접근 제한</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service Layer -> ClientException -> ControllerExceptionHandler -> HTTP Response (4xx)
 *
 * <p>
 * 부작용: 호출자에게 에러 메시지와 함께 4xx 상태 코드 반환
 * 
 * <p>
 * This exception represents errors caused by incorrect requests from clients
 * (API users).
 * 
 * <p>
 * Usage scenarios:
 * <ul>
 * <li>Missing required parameters</li>
 * <li>Invalid data format passed</li>
 * <li>Business rule violations (e.g., attempting to register duplicate
 * bookmark)</li>
 * <li>Accessing non-existent resources</li>
 * </ul>
 * 
 * <p>
 * HTTP response:
 * <ul>
 * <li>When this exception occurs, typically 400 Bad Request status code is
 * returned</li>
 * <li>Different HTTP status codes may be returned depending on the error
 * code</li>
 * <li>The error code's client message is displayed to the client</li>
 * </ul>
 * 
 * <p>
 * This exception is thrown in the service layer and is automatically handled by
 * {@link ControllerExceptionHandler} to convert it to an appropriate HTTP
 * response.
 */
public class ClientException extends CommonException {

	/**
	 * Creates a client exception.
	 * 
	 * <p>
	 * Used when there is no cause exception.
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 */
	public ClientException(ErrorCode errorCode, String debugMessage) {
		super(errorCode, debugMessage);
	}

	/**
	 * Creates a client exception with a cause exception.
	 * 
	 * <p>
	 * Used when expressing a client exception caused by another exception.
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 * @param e            Exception that is the cause of this exception (may be
	 *                     null)
	 */
	public ClientException(ErrorCode errorCode, String debugMessage, Throwable e) {
		super(errorCode, debugMessage, e);
	}
}
