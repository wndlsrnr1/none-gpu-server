package meetings.stt.externalgrant;

import meetings.common.exception.ClientException;

/**
 * 외부 STT 서버용 grant 발급과 introspection을 조율하는 서비스 계약.
 *
 * <p>호출자/맥락: {@code ExternalSttGrantController}가 realtime 사용자 API에서 호출하고, async STT 연동은
 * 내부 서비스가 필요할 때 호출한다.
 *
 * <p>책임/계약:
 * <ul>
 *   <li>사용자와 세션의 회사 접근 권한 확인</li>
 *   <li>realtime/async STT scope에 맞는 grant 발급 위임</li>
 *   <li>외부 STT 서버가 보낸 token introspection 요청 검증</li>
 * </ul>
 *
 * <p>데이터 흐름: Controller 또는 내부 STT 흐름 -> 서비스 권한 검증 -> 토큰 코덱 -> DTO 반환.
 *
 * <p>부작용: DB 변경 없음. 권한 확인을 위한 membership/session 조회만 발생한다.
 *
 * <p>스레드 안전성: 구현체가 요청 단위 지역 값과 불변 설정을 사용한다는 전제에서 공유 상태를 변경하지 않는다.
 *
 * <p>예외: 구현체의 권한, 입력, secret 검증 실패는 각 메서드의 {@link ClientException} 계약을 따른다.
 *
 * <p>반환값: 각 메서드는 grant 발급 DTO 또는 introspection DTO를 반환한다.
 *
 * <p>설명: 이 서비스는 로그인 토큰을 만들지 않는다. 로그인 사용자가 특정 세션의 STT를 열 수 있는지만
 * 확인한다. 외부 서버에는 userId나 companyId 대신 최소 grant 정보만 전달한다.
 */
public interface ExternalSttGrantService {

    /**
     * realtime STT 서버가 사용할 짧은 grant를 발급한다.
     *
     * <p>호출자/맥락: {@code POST /api/v1/stt/external-grants/realtime} endpoint에서 사용자가 STT 연결이나
     * 재연결을 시작할 때 호출한다.
     *
     * <p>책임/계약: 요청 사용자는 ACTIVE membership을 가져야 하며, 세션은 같은 회사에 속해야 한다.
     *
     * <p>데이터 흐름: 인증 사용자 ID와 sessionId -> ACTIVE membership과 세션 회사 검증 -> realtime grant DTO.
     *
     * <p>부작용: DB 변경 없음. 세션 존재 여부와 회사 접근 권한 조회만 수행한다.
     *
     * <p>스레드 안전성: 호출 단위 값만 사용하며 구현체는 공유 가변 상태를 변경하지 않는다.
     *
     * <p>예외: 세션이 없거나, 활성 멤버십이 없거나, 세션 회사가 다르면 {@link ClientException}이 발생한다.
     *
     * <p>반환값: 외부 STT 서버에 전달할 realtime grant와 만료 정보. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: realtime은 장시간 이어질 수 있어 grant를 짧게 반복 발급한다. sessionId가 현재 회사에 속해야
     * 한다. membership이 없으면 로그인 상태와 맞지 않아 실패한다.
     *
     * @param userId access token에서 추출한 요청 사용자 ID. null이면 안 된다.
     * @param sessionId 외부 STT 연결을 허용할 회의 세션 ID. null이면 안 된다.
     * @return 외부 STT 서버에 전달할 realtime grant와 만료 정보. 정상 응답에서는 null이 아니다.
     * @throws ClientException 세션이 없거나, 활성 멤버십이 없거나, 세션 회사가 다를 때
     */
    ExternalSttGrantIssueDto issueRealtimeGrant(Long userId, Long sessionId);

    /**
     * async STT 내부 흐름에서 사용할 grant를 발급한다.
     *
     * <p>호출자/맥락: 외부 async STT 서버가 grant 수신 계약을 확정한 뒤 backend 내부 outbound 흐름에서 호출한다.
     *
     * <p>책임/계약: public 사용자 API로 노출하지 않고, async job ID와 session ID가 있을 때만 grant를 만든다.
     *
     * <p>데이터 흐름: minutesAsyncJobId와 sessionId -> async scope grant -> 외부 STT 요청 헤더 후보.
     *
     * <p>부작용: DB 변경 없음. {@code MinutesAsyncJob} 상태 저장소도 새로 만들지 않는다.
     *
     * <p>스레드 안전성: 호출 단위 값만 사용하며 구현체는 공유 가변 상태를 변경하지 않는다.
     *
     * <p>예외: job ID 또는 session ID가 없으면 {@link ClientException}이 발생한다.
     *
     * <p>반환값: 외부 STT 서버에 전달할 async grant와 만료 정보. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: async grant는 사용자 public API로 직접 노출하지 않는다. 작업 상태는 기존 MinutesAsyncJob이
     * 계속 기준이다. 여기서는 외부 서버가 확인할 짧은 권한 표만 만든다.
     *
     * @param minutesAsyncJobId async 회의록 작업 ID. null이면 안 된다.
     * @param sessionId async STT 대상 회의 세션 ID. null이면 안 된다.
     * @return 외부 STT 서버에 전달할 async grant와 만료 정보. 정상 응답에서는 null이 아니다.
     * @throws ClientException job ID 또는 session ID가 없을 때
     */
    ExternalSttGrantIssueDto issueAsyncGrant(Long minutesAsyncJobId, Long sessionId);

    /**
     * 외부 STT 서버가 전달한 grant token을 검사한다.
     *
     * <p>호출자/맥락: {@code POST /api/v1/stt/external-grants/introspect} endpoint에서 외부 STT 서버가 호출한다.
     *
     * <p>책임/계약: integration secret이 맞을 때만 token 검증으로 넘어가며, token 실패는 inactive로 응답한다.
     *
     * <p>데이터 흐름: integration secret과 token -> secret 검증 -> JWT 서명/만료/scope/audience 검증 -> 결과 DTO.
     *
     * <p>부작용: 없음. token 상태 저장, revoke 목록, Redis 조회는 v1 범위에 없다.
     *
     * <p>스레드 안전성: 호출 단위 값만 사용하며 구현체는 공유 가변 상태를 변경하지 않는다.
     *
     * <p>예외: integration secret이 없거나 일치하지 않으면 {@link ClientException}이 발생한다.
     *
     * <p>반환값: active 여부와 최소 grant claim 정보. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: introspection은 토큰이 지금 유효한지 묻는 절차다. secret이 틀리면 호출자 자체를 거부한다.
     * token이 틀리면 예외 대신 active=false로 응답한다.
     *
     * @param integrationSecret 외부 STT 서버 인증용 {@code X-External-Stt-Secret} 값. null 또는 blank이면 실패한다.
     * @param token 검사할 external STT grant JWT. null 또는 blank이면 inactive 결과가 된다.
     * @return active 여부와 최소 grant claim 정보. 정상 응답에서는 null이 아니다.
     * @throws ClientException integration secret이 없거나 일치하지 않을 때
     */
    ExternalSttGrantIntrospectionDto introspect(String integrationSecret, String token);
}
