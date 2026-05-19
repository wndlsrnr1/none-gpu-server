package meetings.stt.externalgrant.controller.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 외부 STT grant introspection 요청 DTO.
 *
 * <p>호출자/맥락: 외부 STT 서버가 {@code POST /api/v1/stt/external-grants/introspect} 호출 시 JSON body로
 * 전달한다.
 *
 * <p>책임/계약: request body의 token 필드를 필수 문자열로 받는다. 호출자 인증 secret은 header로 분리된다.
 *
 * <p>데이터 흐름: JSON body의 token -> controller validation -> service introspection.
 *
 * <p>부작용: 없음. 입력 값 보관과 빈 문자열 검증만 수행한다.
 *
 * <p>스레드 안전성: 요청마다 새 인스턴스로 역직렬화되며 공유 상태로 재사용하지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. token 누락과 blank 검증은 controller validation에서 수행된다.
 *
 * <p>반환값: controller 입력 모델이며 Lombok getter/setter로 token을 읽고 쓴다.
 *
 * <p>설명: token은 backend가 발급한 external STT grant다. 호출자 인증 secret은 body가 아니라 header로 온다.
 * token이 비어 있으면 controller validation에서 실패한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExternalSttGrantIntrospectionRequest {

    /** 검사할 external STT grant JWT. */
    @NotBlank
    private String token;
}
