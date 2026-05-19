package meetings.common.controller;

import meetings.common.exception.ErrorCode;
import lombok.Data;
import lombok.RequiredArgsConstructor;

/**
 * REST API 응답을 감싸는 공통 응답 클래스 / Common response class that wraps REST API responses.
 * 
 * <p>
 * 맥락: 모든 API 응답을 일관된 형식(성공 여부, 데이터, 에러 정보)으로 감싸서 반환합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>API 응답 규격화</li>
 *   <li>성공 및 실패 상황에 따른 데이터/에러 정보 구조화</li>
 *   <li>정적 팩토리 메서드를 통한 일관된 생성 방식 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Business Logic Result -> RestResponse -> JSON Output
 *
 * <p>
 * 부작용: 모든 응답이 동일한 최상위 구조를 갖게 됨
 * 
 * <p>
 * This class provides all API responses in a consistent format.
 * Both success and failure responses can be expressed using this class.
 * 
 * <p>
 * Response structure:
 * <ul>
 * <li>Success response: {@code errorCode} and {@code errorMessage} are null,
 * {@code body} contains data</li>
 * <li>Failure response: {@code errorCode} and {@code errorMessage} contain
 * error information, {@code body} is null</li>
 * </ul>
 * 
 * <p>
 * Usage example:
 * 
 * <pre>{@code
 * // Success response
 * RestResponse<List<BookmarkResponse>> response = RestResponse.success(bookmarkList);
 * 
 * // Failure response
 * RestResponse<Void> errorResponse = RestResponse.fail(ErrorCode.BAD_REQUEST);
 * }</pre>
 * 
 * <p>
 * This class uses generics to hold various types of data.
 * 
 * @param <T> Type of data to be included in the response body
 */
@Data
@RequiredArgsConstructor
public class RestResponse<T> {

    /** Error code (null on success, error code on failure). */
    private final ErrorCode errorCode;

    /** Error message (null on success, client message on failure). */
    private final String errorMessage;

    /** Response body data (contains data on success, null on failure). */
    private final T body;

    /**
     * Default constructor.
     * 
     * <p>
     * This constructor is only used by static factory methods.
     * Should not be called directly from outside.
     */
    private RestResponse() {
        this.errorCode = null;
        this.errorMessage = null;
        this.body = null;
    }

    /**
     * Creates a success response (no data).
     * 
     * <p>
     * This method is used when an operation succeeds but there is no data to
     * return.
     * For example, when a delete operation succeeds.
     * 
     * <p>
     * Response structure:
     * <ul>
     * <li>{@code errorCode}: null</li>
     * <li>{@code errorMessage}: null</li>
     * <li>{@code body}: null</li>
     * </ul>
     * 
     * @param <T> Response type (not used but required for type safety)
     * @return Success response object (no data)
     */
    public static <T> RestResponse<T> success() {
        return new RestResponse<>(null, null, null);
    }

    /**
     * Creates a success response (with data).
     * 
     * <p>
     * This method is used when an operation succeeds and there is data to return.
     * For example, when returning results from a query or create operation.
     * 
     * <p>
     * Response structure:
     * <ul>
     * <li>{@code errorCode}: null</li>
     * <li>{@code errorMessage}: null</li>
     * <li>{@code body}: Passed data</li>
     * </ul>
     * 
     * @param <T>  Type of data in the response body
     * @param body Data to include in the response body (may be null)
     * @return Success response object (with data)
     */
    public static <T> RestResponse<T> success(T body) {
        return new RestResponse<>(null, null, body);
    }

    /**
     * Creates a failure response.
     * 
     * <p>
     * This method is used when an operation fails.
     * Automatically sets the message to display to clients based on the error code.
     * 
     * <p>
     * Response structure:
     * <ul>
     * <li>{@code errorCode}: Passed error code</li>
     * <li>{@code errorMessage}: Client message from the error code</li>
     * <li>{@code body}: null</li>
     * </ul>
     * 
     * @param <T>       Response type (not used but required for type safety)
     * @param errorCode Error code representing the type of error (must not be null)
     * @return Failure response object
     */
    public static <T> RestResponse<T> fail(ErrorCode errorCode) {
        return new RestResponse<>(errorCode, errorCode.getClientMessage(), null);
    }
}
