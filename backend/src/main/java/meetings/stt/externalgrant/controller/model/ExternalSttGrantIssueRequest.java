package meetings.stt.externalgrant.controller.model;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * realtime 외부 STT grant 발급 요청 DTO.
 *
 * <p>호출자/맥락: frontend가 {@code POST /api/v1/stt/external-grants/realtime} 호출 시 JSON body로 전달한다.
 *
 * <p>책임/계약: request body의 sessionId 필드를 필수 값으로 받는다. 사용자 ID는 bearer access token에서 온다.
 *
 * <p>데이터 흐름: JSON body의 sessionId -> controller validation -> service 권한 검증.
 *
 * <p>부작용: 없음. 이 DTO는 입력 값 보관과 기본 null 검증만 수행한다.
 *
 * <p>스레드 안전성: 요청마다 새 인스턴스로 역직렬화되며 공유 상태로 재사용하지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. sessionId 누락 검증은 controller validation에서 수행된다.
 *
 * <p>반환값: controller 입력 모델이며 Lombok getter/setter로 sessionId를 읽고 쓴다.
 *
 * <p>설명: 사용자는 세션 ID만 보내면 된다. 로그인 사용자는 bearer access token에서 확인한다. sessionId가 없으면
 * controller validation에서 실패한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalSttGrantIssueRequest {

    /** realtime STT grant 발급 대상 회의 세션 ID. */
    @NotNull
    private Long sessionId;
}
