package meetings.common.exception;

import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 애플리케이션에서 사용하는 모든 예외의 최상위 클래스 / Base class for all exceptions used in the application.
 * 
 * <p>
 * 맥락: {@link ClientException}과 {@link ServerException}의 공통 기능을 제공하는 추상 클래스입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>에러 코드와 디버그 메시지 관리</li>
 *   <li>예외 발생 원인(Cause) 추적 지원</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Business Logic -> CommonException Subclasses -> Exception Handler
 *
 * <p>
 * 부작용: 없음 (추상 클래스로 직접 인스턴스화 불가)
 * 
 * <p>
 * This class is an abstract class that provides common functionality for
 * client exceptions ({@link ClientException}) and server exceptions
 * ({@link ServerException}).
 * 
 * <p>
 * Exception handling structure:
 * <ul>
 * <li>All exceptions include an error code and debug message</li>
 * <li>Error code determines the message to display to clients and HTTP status
 * code</li>
 * <li>Debug message helps developers diagnose problems</li>
 * </ul>
 * 
 * <p>
 * Do not use this class directly; use subclasses {@link ClientException} or
 * {@link ServerException} instead.
 */
@Getter
@EqualsAndHashCode(callSuper = true)
public abstract class CommonException extends RuntimeException {

	/** Error code representing the type of exception. */
	private ErrorCode errorCode;

	/** Detailed message for developers to diagnose problems. */
	private String debugMessage;

	/**
	 * Creates an exception object.
	 * 
	 * <p>
	 * This constructor creates an exception with only an error code and debug
	 * message.
	 * Used when there is no cause exception.
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 */
	public CommonException(ErrorCode errorCode, String debugMessage) {
		super(debugMessage);
		this.errorCode = errorCode;
	}

	/**
	 * Creates an exception object with a cause exception.
	 * 
	 * <p>
	 * This constructor creates an exception with an error code, debug message, and
	 * cause exception.
	 * Used when expressing an exception caused by another exception.
	 * 
	 * <p>
	 * Reasons for including a cause exception:
	 * <ul>
	 * <li>Can trace the exception occurrence path</li>
	 * <li>Stack trace includes information about the cause exception</li>
	 * <li>Makes problem diagnosis easier</li>
	 * </ul>
	 * 
	 * @param errorCode    Error code representing the type of exception (must not
	 *                     be null)
	 * @param debugMessage Detailed message for developers to diagnose the problem
	 *                     (must not be null)
	 * @param e            Exception that is the cause of this exception (may be
	 *                     null)
	 */
	public CommonException(ErrorCode errorCode, String debugMessage, Throwable e) {
		super(debugMessage, e);
		this.errorCode = errorCode;
		this.debugMessage = debugMessage;
	}
}
