package meetings.stt.externalgrant;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * 외부 STT grant 발급 결과를 서비스 계층에서 전달하는 DTO.
 *
 * <p>호출자/맥락: {@link ExternalSttGrantService} 구현체가 생성하고 controller response DTO가 HTTP 응답으로
 * 변환한다.
 *
 * <p>책임/계약: external STT token과 만료/재발급 권장 시각만 담는다. 사용자 식별자와 회사 식별자는
 * 포함하지 않는다.
 *
 * <p>데이터 흐름: token codec 발급 결과 -> service DTO -> controller response -> frontend 또는 내부
 * outbound 흐름.
 *
 * <p>부작용: 없음. grant 문자열과 시간 정보만 보관한다.
 *
 * <p>스레드 안전성: 모든 필드가 final이며 생성 후 변경되지 않아 공유해도 안전하다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. 필드 생성 계약은 builder 호출자와 발급 서비스가 보장한다.
 *
 * <p>반환값: 이 타입 자체는 반환 컨테이너이며 null 필드 계약은 생성하는 서비스와 codec이 정한다.
 *
 * <p>설명: externalSttToken은 외부 STT 서버가 검증할 짧은 JWT다. expiresAt은 완전 만료 시각이다.
 * renewAfter는 만료 전에 다시 발급받기 좋은 시각이다.
 */
@Getter
@Builder
public class ExternalSttGrantIssueDto {

    /** 외부 STT 서버에 전달할 STT 전용 grant JWT. */
    private final String externalSttToken;

    /** grant가 더 이상 유효하지 않은 절대 시각. */
    private final Instant expiresAt;

    /** realtime 연결이 끊기기 전에 재발급을 시도할 권장 시각. */
    private final Instant renewAfter;
}
