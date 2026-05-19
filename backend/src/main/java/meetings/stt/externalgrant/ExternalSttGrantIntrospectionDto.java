package meetings.stt.externalgrant;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * 외부 STT grant introspection 결과를 표현하는 서비스 DTO.
 *
 * <p>호출자/맥락: {@link ExternalSttGrantTokenCodec}이 token 검증 결과로 생성하고 controller response DTO가
 * 외부 STT 서버 응답 형태로 변환한다.
 *
 * <p>책임/계약: active 여부와 외부 STT 서버가 알아야 하는 최소 claim만 표현한다. userId와 companyId는
 * 포함하지 않는다.
 *
 * <p>데이터 흐름: external STT grant JWT -> 서명/만료/scope/audience 검사 -> active 또는 inactive DTO.
 *
 * <p>부작용: 없음. 저장소 조회나 revoke 처리를 하지 않는다.
 *
 * <p>스레드 안전성: 모든 필드가 final이며 DTO 생성 후 상태가 바뀌지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. active/inactive 생성 계약은 정적 팩토리가 정한다.
 *
 * <p>반환값: 이 타입 자체는 introspection 결과 컨테이너이며 inactive일 때 세부 필드는 null일 수 있다.
 *
 * <p>설명: active=true는 외부 STT 서버가 token을 받아도 된다는 뜻이다. inactive는 만료, 변조,
 * scope 불일치를 하나로 묶는다. 실패 사유를 자세히 노출하지 않는다.
 */
@Getter
@Builder
public class ExternalSttGrantIntrospectionDto {

    /** grant가 현재 사용 가능한지 여부. */
    private final boolean active;

    /** 허용된 STT 권한 범위. 예: {@code stt:realtime}, {@code stt:async}. */
    private final String scope;

    /** STT 처리 대상 회의 세션 ID. inactive일 때는 null이다. */
    private final Long sessionId;

    /** async grant에만 포함되는 회의록 비동기 작업 ID. realtime grant에서는 null이다. */
    private final Long minutesAsyncJobId;

    /** grant 만료 시각. inactive일 때는 null이다. */
    private final Instant expiresAt;

    /**
     * 유효한 grant introspection 결과를 생성한다.
     *
     * <p>호출자/맥락: token codec이 JWT 검증을 모두 통과한 뒤 호출한다.
     *
     * <p>책임/계약: active=true 결과만 만들며 realtime grant에서는 minutesAsyncJobId를 null로 둘 수 있다.
     *
     * <p>데이터 흐름: JWT claim -> typed DTO 필드 -> controller response.
     *
     * <p>부작용: 없음. 새 DTO 인스턴스만 생성한다.
     *
     * <p>스레드 안전성: 지역 값으로 새 객체를 만들어 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 별도 검증을 수행하지 않으므로 잘못된 값도 그대로 DTO에 담긴다.
     *
     * <p>반환값: active=true introspection DTO이며 정상 생성 시 null이 아니다.
     *
     * <p>설명: realtime이면 sessionId만 있으면 된다. async이면 sessionId와 job ID가 함께 필요하다.
     * 검증은 이 팩토리 전에 끝나야 한다.
     *
     * @param scope 검증된 STT grant scope. null이면 안 된다.
     * @param sessionId 검증된 세션 ID. null이면 안 된다.
     * @param minutesAsyncJobId async grant 작업 ID. realtime grant에서는 null일 수 있다.
     * @param expiresAt grant 만료 시각. null이면 안 된다.
     * @return active=true introspection DTO. 정상 생성 시 null이 아니다.
     */
    public static ExternalSttGrantIntrospectionDto active(
            String scope,
            Long sessionId,
            Long minutesAsyncJobId,
            Instant expiresAt) {
        return ExternalSttGrantIntrospectionDto.builder()
                .active(true)
                .scope(scope)
                .sessionId(sessionId)
                .minutesAsyncJobId(minutesAsyncJobId)
                .expiresAt(expiresAt)
                .build();
    }

    /**
     * 유효하지 않은 grant introspection 결과를 생성한다.
     *
     * <p>호출자/맥락: token이 비어 있거나, 만료되었거나, 서명/scope/audience 검증에 실패했을 때 호출한다.
     *
     * <p>책임/계약: 실패 사유를 세분화하지 않고 active=false만 전달한다.
     *
     * <p>데이터 흐름: 검증 실패 -> active=false DTO -> 외부 STT 서버 응답.
     *
     * <p>부작용: 없음. 새 DTO 인스턴스만 생성한다.
     *
     * <p>스레드 안전성: 지역 값으로 새 객체를 만들어 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 없음. 실패 결과 생성을 위해 별도 입력을 받지 않는다.
     *
     * <p>반환값: active=false introspection DTO이며 scope, sessionId, minutesAsyncJobId, expiresAt은 null이다.
     *
     * <p>설명: 외부 STT 서버는 active=false만 보고 요청을 거부하면 된다. 실패 사유를 숨겨 token 구조를
     * 추측하기 어렵게 한다.
     *
     * @return active=false introspection DTO. 정상 생성 시 null이 아니다.
     */
    public static ExternalSttGrantIntrospectionDto inactive() {
        return ExternalSttGrantIntrospectionDto.builder()
                .active(false)
                .build();
    }
}
