package meetings.common.exception;

/**
 * 서버 내부 오류를 나타내는 예외 클래스 / Exception class representing server internal errors.
 * 
 * <p>
 * 맥락: 서버 측의 문제(DB 연결 실패, 외부 API 오류 등)로 인해 발생하며, 시스템 장애 시 던져집니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>데이터베이스 연결 및 쿼리 오류 처리</li>
 *   <li>외부 연동 서비스 실패 대응</li>
 *   <li>예기치 않은 시스템 예외 상황 표현</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service/Infra Layer -> ServerException -> ControllerExceptionHandler -> HTTP Response (5xx)
 *
 * <p>
 * 부작용: 호출자에게 일반적인 에러 메시지를 반환하고 상세 내용은 서버 로그에 기록
 * 
 * <p>
 * This exception represents errors caused by server-side issues.
 * The client's request is correct, but a problem occurred during server
 * processing.
 * 
 * <p>
 * Usage scenarios:
 * <ul>
 * <li>Database connection failures</li>
 * <li>External API call failures</li>
 * <li>Unexpected system errors</li>
 * <li>Exceptions occurring during data processing</li>
 * </ul>
 * 
 * <p>
 * HTTP response:
 * <ul>
 * <li>When this exception occurs, typically 500 Internal Server Error status
 * code is returned</li>
 * <li>Different HTTP status codes may be returned depending on the error
 * code</li>
 * <li>A general error message is displayed to clients, and detailed information
 * is only logged</li>
 * </ul>
 * 
 * <p>
 * This exception is thrown in the service layer and is automatically handled by
 * {@link ControllerExceptionHandler} to convert it to an appropriate HTTP
 * response.
 */
public class ServerException extends CommonException {

	/**
	 * Creates a server exception.
	 * 
	 * <p>
	 * Used when there is no cause exception.
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 */
	public ServerException(ErrorCode errorCode, String debugMessage) {
		super(errorCode, debugMessage);
	}

	/**
	 * Creates a server exception with a cause exception.
	 * 
	 * <p>
	 * Used when expressing a server exception caused by another exception.
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 * @param e            Exception that is the cause of this exception (may be
	 *                     null)
	 */
	public ServerException(ErrorCode errorCode, String debugMessage, Throwable e) {
		super(errorCode, debugMessage, e);
	}
}
