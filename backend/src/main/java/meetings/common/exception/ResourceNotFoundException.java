package meetings.common.exception;

/**
 * 요청한 리소스를 찾을 수 없을 때 발생하는 예외 / Exception thrown when a requested resource is not found.
 * 
 * <p>
 * 맥락: 특정 ID로 조회 시 데이터가 존재하지 않는 경우 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>리소스 부재 상황을 명확한 메시지로 표현</li>
 *   <li>NOT_FOUND 에러 코드와 결합하여 404 응답 유도</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Repository (Optional.empty) -> Service -> ResourceNotFoundException -> 404 Response
 *
 * <p>
 * 부작용: 사용자에게 리소스를 찾을 수 없음을 알림
 */
public class ResourceNotFoundException extends ClientException {

    public ResourceNotFoundException(String resourceName, Object fieldValue) {
        super(ErrorCode.NOT_FOUND, String.format("%s not found with id: %s", resourceName, fieldValue));
    }

    public ResourceNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }
}
