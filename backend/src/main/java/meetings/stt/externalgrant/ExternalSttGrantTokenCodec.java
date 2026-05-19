package meetings.stt.externalgrant;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * 외부 STT grant JWT의 서명, 발급, introspection 파싱을 담당하는 코덱.
 *
 * <p>호출자/맥락: {@link ExternalSttGrantServiceImpl}이 realtime/async grant를 만들거나 introspection 결과를
 * 계산할 때 호출한다.
 *
 * <p>책임/계약:
 * <ul>
 *   <li>STT 전용 claim을 가진 JWT 생성</li>
 *   <li>서명, 만료, token_use, scope, audience 검증</li>
 *   <li>검증 실패를 예외 대신 inactive 결과로 변환</li>
 * </ul>
 *
 * <p>데이터 흐름: 세션/작업 식별자와 만료 시각 -> JWT -> introspection DTO.
 *
 * <p>부작용: 없음. 외부 API 호출, DB 조회, Redis 조회를 하지 않는다.
 *
 * <p>스레드 안전성: final 설정과 clock만 참조하며 호출 단위 지역 값으로 token을 만든다.
 *
 * <p>예외: 발급 시 서명키가 HMAC-SHA 요구 길이를 만족하지 않으면 예외가 발생하고, introspection 파싱 실패는
 * inactive 결과로 변환한다.
 *
 * <p>반환값: public 메서드가 grant 발급 DTO 또는 introspection DTO를 반환한다.
 *
 * <p>설명: Codec은 인코딩과 디코딩을 맡는 작은 도구다. 여기서는 사용자 access token이 아니라 외부 STT
 * grant만 다룬다. userId와 companyId는 token claim에 넣지 않는다.
 */
@Component
public class ExternalSttGrantTokenCodec {

    private static final String TOKEN_USE_CLAIM = "token_use";
    private static final String TOKEN_USE = "external_stt";
    private static final String SCOPE_CLAIM = "scope";
    private static final String SESSION_ID_CLAIM = "sessionId";
    private static final String MINUTES_ASYNC_JOB_ID_CLAIM = "minutesAsyncJobId";
    private static final String REALTIME_SCOPE = "stt:realtime";
    private static final String ASYNC_SCOPE = "stt:async";
    private static final String REALTIME_AUDIENCE = "realtime-stt";
    private static final String ASYNC_AUDIENCE = "async-stt";

    private final ExternalSttGrantConfig config;
    private final Clock clock;

    /**
     * 운영용 시스템 시계를 사용하는 token codec을 생성한다.
     *
     * <p>호출자/맥락: Spring 컨테이너가 grant 서비스에 주입할 bean을 만들 때 호출한다.
     *
     * <p>책임/계약: 운영에서는 UTC 시스템 시계로 JWT 발급/검증 시각을 계산한다.
     *
     * <p>데이터 흐름: 설정 객체 -> codec -> 서비스 계층.
     *
     * <p>부작용: 없음. 설정 객체 참조만 보관한다.
     *
     * <p>스레드 안전성: 생성 후 필드가 바뀌지 않아 singleton bean으로 공유해도 안전하다.
     *
     * <p>예외: 생성자 자체는 검증 예외를 던지지 않는다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: 운영 환경에서는 현재 시간을 시스템 시계에서 읽는다. 테스트에서는 고정 시계를 넣어 만료 검증을
     * 안정화한다. 서명키는 설정 객체에서 읽는다.
     *
     * @param config 외부 STT grant 서명과 TTL 관련 설정. null이면 안 된다.
     */
    @Autowired
    public ExternalSttGrantTokenCodec(ExternalSttGrantConfig config) {
        this(config, Clock.systemUTC());
    }

    /**
     * 테스트 가능한 시계를 주입받는 token codec을 생성한다.
     *
     * <p>호출자/맥락: 단위 테스트에서 만료 시각과 renewAfter 계산을 고정하기 위해 사용한다.
     *
     * <p>책임/계약: 외부에서 전달한 {@link Clock}으로 JWT 발급/검증 시각을 재현 가능하게 만든다.
     *
     * <p>데이터 흐름: 설정 객체와 clock -> codec 필드 -> 발급/검증 메서드.
     *
     * <p>부작용: 없음. 설정 객체와 clock 참조만 보관한다.
     *
     * <p>스레드 안전성: 생성 후 필드가 바뀌지 않아 공유해도 안전하다.
     *
     * <p>예외: 생성자 자체는 검증 예외를 던지지 않는다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: Clock은 현재 시간을 읽는 객체다. 고정 Clock을 쓰면 테스트가 실행 시각에 흔들리지 않는다.
     * 운영 경로에서는 public 생성자를 사용한다.
     *
     * @param config 외부 STT grant 설정. null이면 안 된다.
     * @param clock 발급과 검증에 사용할 기준 시계. null이면 안 된다.
     */
    ExternalSttGrantTokenCodec(ExternalSttGrantConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    /**
     * realtime STT scope를 가진 grant JWT를 발급한다.
     *
     * <p>호출자/맥락: realtime grant 발급 서비스가 세션 권한 검증을 마친 뒤 호출한다.
     *
     * <p>책임/계약: realtime-stt audience와 stt:realtime scope를 가진 external STT JWT를 만든다.
     *
     * <p>데이터 흐름: sessionId와 expiresAt -> realtime claim JWT -> 발급 DTO.
     *
     * <p>부작용: 없음. 저장소나 외부 API를 호출하지 않는다.
     *
     * <p>스레드 안전성: UUID와 JWT builder를 호출 단위로 생성해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 서명 비밀키가 HMAC-SHA 요구 길이를 만족하지 않으면 {@link IllegalArgumentException}이 발생한다.
     *
     * <p>반환값: realtime grant와 만료/재발급 권장 시각. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: realtime grant는 실시간 STT 서버만 받는 짧은 표다. audience는 realtime-stt로 고정된다.
     * 장시간 회의는 같은 endpoint에서 새 표를 반복 발급받는다.
     *
     * @param sessionId STT 연결 대상 세션 ID. null이면 안 된다.
     * @param expiresAt grant 만료 시각. null이면 안 되며 현재 시각 이후여야 한다.
     * @return realtime grant와 만료/재발급 권장 시각. 정상 응답에서는 null이 아니다.
     * @throws IllegalArgumentException 서명 비밀키가 HMAC-SHA 요구 길이를 만족하지 않을 때
     */
    public ExternalSttGrantIssueDto issueRealtimeGrant(Long sessionId, Instant expiresAt) {
        Instant issuedAt = clock.instant();
        String token = Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setAudience(REALTIME_AUDIENCE)
                .claim(TOKEN_USE_CLAIM, TOKEN_USE)
                .claim(SCOPE_CLAIM, REALTIME_SCOPE)
                .claim(SESSION_ID_CLAIM, sessionId)
                .setIssuedAt(Date.from(issuedAt))
                .setExpiration(Date.from(expiresAt))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        return ExternalSttGrantIssueDto.builder()
                .externalSttToken(token)
                .expiresAt(expiresAt)
                .renewAfter(calculateRenewAfter(issuedAt, expiresAt))
                .build();
    }

    /**
     * async STT scope를 가진 grant JWT를 발급한다.
     *
     * <p>호출자/맥락: async STT outbound 계약이 활성화될 때 내부 서비스가 작업 ID와 세션 ID로 호출한다.
     *
     * <p>책임/계약: async-stt audience와 stt:async scope를 가진 external STT JWT를 만든다.
     *
     * <p>데이터 흐름: minutesAsyncJobId, sessionId, expiresAt -> async claim JWT -> 발급 DTO.
     *
     * <p>부작용: 없음. 저장소나 외부 API를 호출하지 않는다.
     *
     * <p>스레드 안전성: UUID와 JWT builder를 호출 단위로 생성해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 서명 비밀키가 HMAC-SHA 요구 길이를 만족하지 않으면 {@link IllegalArgumentException}이 발생한다.
     *
     * <p>반환값: async grant와 만료/재발급 권장 시각. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: async grant는 배치 STT 서버가 특정 작업을 확인할 때 쓴다. audience는 async-stt로 고정된다.
     * 작업 상태 저장은 이 클래스가 아니라 기존 async job 흐름이 맡는다.
     *
     * @param minutesAsyncJobId 외부 STT와 연결될 async 회의록 작업 ID. null이면 안 된다.
     * @param sessionId STT 처리 대상 세션 ID. null이면 안 된다.
     * @param expiresAt grant 만료 시각. null이면 안 되며 현재 시각 이후여야 한다.
     * @return async grant와 만료/재발급 권장 시각. 정상 응답에서는 null이 아니다.
     * @throws IllegalArgumentException 서명 비밀키가 HMAC-SHA 요구 길이를 만족하지 않을 때
     */
    public ExternalSttGrantIssueDto issueAsyncGrant(Long minutesAsyncJobId, Long sessionId, Instant expiresAt) {
        Instant issuedAt = clock.instant();
        String token = Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setAudience(ASYNC_AUDIENCE)
                .claim(TOKEN_USE_CLAIM, TOKEN_USE)
                .claim(SCOPE_CLAIM, ASYNC_SCOPE)
                .claim(SESSION_ID_CLAIM, sessionId)
                .claim(MINUTES_ASYNC_JOB_ID_CLAIM, minutesAsyncJobId)
                .setIssuedAt(Date.from(issuedAt))
                .setExpiration(Date.from(expiresAt))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        return ExternalSttGrantIssueDto.builder()
                .externalSttToken(token)
                .expiresAt(expiresAt)
                .renewAfter(calculateRenewAfter(issuedAt, expiresAt))
                .build();
    }

    /**
     * 외부 STT grant JWT를 검증하고 introspection 결과로 변환한다.
     *
     * <p>호출자/맥락: {@link ExternalSttGrantServiceImpl#introspect(String, String)}가 integration secret 검증을
     * 마친 뒤 호출한다.
     *
     * <p>책임/계약: 서명, 만료, token_use, scope, audience, 필수 ID claim을 확인하고 실패를 inactive로 묶는다.
     *
     * <p>데이터 흐름: token 문자열 -> JWT 파서 -> claim 검증 -> active/inactive DTO.
     *
     * <p>부작용: 없음. token 저장소나 revoke 목록을 조회하지 않는다.
     *
     * <p>스레드 안전성: parser와 claim 객체를 호출 단위로 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: JWT 파싱과 검증 예외는 밖으로 전파하지 않고 inactive 결과로 변환한다.
     *
     * <p>반환값: token이 유효하면 active DTO, 아니면 inactive DTO. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: token이 비어 있거나 잘못되면 예외를 밖으로 던지지 않는다. 외부 STT 서버에는 active=false만
     * 알려준다. secret 검증은 서비스가 먼저 처리한다.
     *
     * @param token 검사할 external STT grant JWT. null 또는 blank이면 inactive 결과가 된다.
     * @return token이 유효하면 active DTO, 아니면 inactive DTO. 정상 응답에서는 null이 아니다.
     */
    public ExternalSttGrantIntrospectionDto introspect(String token) {
        if (token == null || token.isBlank()) {
            return ExternalSttGrantIntrospectionDto.inactive();
        }

        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .setClock(() -> Date.from(clock.instant()))
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return toIntrospection(claims);
        } catch (Exception e) {
            return ExternalSttGrantIntrospectionDto.inactive();
        }
    }

    /**
     * JWT claims를 active 또는 inactive introspection DTO로 변환한다.
     *
     * <p>호출자/맥락: {@link #introspect(String)}가 JWT 파싱에 성공한 뒤 호출한다.
     *
     * <p>책임/계약: token_use, scope, audience, sessionId, async job ID 필수 조건을 확인한다.
     *
     * <p>데이터 흐름: Claims -> STT grant claim 검사 -> active 또는 inactive DTO.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 전달받은 Claims와 지역 값만 읽어 공유 상태를 변경하지 않는다.
     *
     * <p>예외: claim 값이 계약과 다르면 예외 대신 inactive DTO를 반환한다.
     *
     * <p>반환값: 검증된 claim이면 active DTO, 아니면 inactive DTO. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: realtime token에는 sessionId가 필요하다. async token에는 sessionId와 minutesAsyncJobId가
     * 모두 필요하다. audience와 scope가 서로 맞지 않으면 inactive가 된다.
     *
     * @param claims JWT 파서가 반환한 claim 묶음. null이면 안 된다.
     * @return active 또는 inactive introspection DTO. 정상 응답에서는 null이 아니다.
     */
    private ExternalSttGrantIntrospectionDto toIntrospection(Claims claims) {
        String tokenUse = claims.get(TOKEN_USE_CLAIM, String.class);
        String scope = claims.get(SCOPE_CLAIM, String.class);
        String audience = claims.getAudience();

        if (!TOKEN_USE.equals(tokenUse)) {
            return ExternalSttGrantIntrospectionDto.inactive();
        }
        if (!isExpectedAudience(scope, audience)) {
            return ExternalSttGrantIntrospectionDto.inactive();
        }

        Long sessionId = getLongClaim(claims, SESSION_ID_CLAIM);
        Long minutesAsyncJobId = getLongClaim(claims, MINUTES_ASYNC_JOB_ID_CLAIM);
        if (sessionId == null || (ASYNC_SCOPE.equals(scope) && minutesAsyncJobId == null)) {
            return ExternalSttGrantIntrospectionDto.inactive();
        }

        return ExternalSttGrantIntrospectionDto.active(
                scope,
                sessionId,
                minutesAsyncJobId,
                claims.getExpiration().toInstant());
    }

    /**
     * scope와 audience 조합이 STT grant 계약과 일치하는지 확인한다.
     *
     * <p>호출자/맥락: {@link #toIntrospection(Claims)}가 claim 조합을 검증할 때 호출한다.
     *
     * <p>책임/계약: realtime scope는 realtime-stt audience, async scope는 async-stt audience만 허용한다.
     *
     * <p>데이터 흐름: scope/audience 문자열 -> 허용 조합 비교 -> boolean.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 상수와 지역 값만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 없음. 알 수 없는 scope나 audience는 false로 반환한다.
     *
     * <p>반환값: 허용된 scope/audience 조합이면 true, 아니면 false.
     *
     * <p>설명: scope는 권한 범위이고 audience는 받을 서버이다. 둘이 어긋나면 token을 다른 STT 서버에
     * 재사용할 수 있으므로 inactive로 본다.
     *
     * @param scope JWT의 STT grant scope. null일 수 있다.
     * @param audience JWT audience. null일 수 있다.
     * @return 허용된 조합이면 true, 아니면 false.
     */
    private boolean isExpectedAudience(String scope, String audience) {
        if (REALTIME_SCOPE.equals(scope)) {
            return REALTIME_AUDIENCE.equals(audience);
        }
        if (ASYNC_SCOPE.equals(scope)) {
            return ASYNC_AUDIENCE.equals(audience);
        }
        return false;
    }

    /**
     * JWT claim에서 숫자 ID를 Long으로 읽는다.
     *
     * <p>호출자/맥락: {@link #toIntrospection(Claims)}가 sessionId와 minutesAsyncJobId를 읽을 때 호출한다.
     *
     * <p>책임/계약: 숫자로 저장된 claim만 Long으로 변환하고 다른 타입은 누락으로 본다.
     *
     * <p>데이터 흐름: Claims와 claim 이름 -> Number 여부 확인 -> Long 또는 null.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 전달받은 Claims를 읽기만 하며 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 없음. 타입이 다르거나 값이 없으면 null을 반환한다.
     *
     * <p>반환값: 숫자 claim이면 Long 값, 없거나 숫자가 아니면 null.
     *
     * <p>설명: JWT library가 정수 claim을 Integer나 Long으로 줄 수 있다. Number로 받아 Long으로 맞춘다.
     * 문자열 ID는 이 grant 계약에서 허용하지 않는다.
     *
     * @param claims JWT 파서가 반환한 claim 묶음. null이면 안 된다.
     * @param name 읽을 claim 이름. null이면 안 된다.
     * @return 숫자 claim이면 Long 값, 없거나 숫자가 아니면 null.
     */
    private Long getLongClaim(Claims claims, String name) {
        Object value = claims.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    /**
     * grant 재발급 권장 시각을 계산한다.
     *
     * <p>호출자/맥락: realtime/async grant 발급 메서드가 응답 DTO를 만들 때 호출한다.
     *
     * <p>책임/계약: 발급 시각과 만료 시각 사이 수명의 80% 지점을 재발급 권장 시각으로 정한다.
     *
     * <p>데이터 흐름: issuedAt/expiresAt -> lifetime seconds 계산 -> issuedAt + 80%.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 시간 인자와 지역 값만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: issuedAt 또는 expiresAt이 null이면 {@link NullPointerException}이 발생한다.
     *
     * <p>반환값: 만료 전 재발급을 권장하는 절대 시각. 정상 입력에서는 null이 아니다.
     *
     * <p>설명: renewAfter는 만료 시각이 아니다. client가 여유 있게 새 grant를 받기 위한 기준이다.
     * 너무 늦게 갱신하면 realtime 연결이 끊길 수 있다.
     *
     * @param issuedAt grant 발급 시각. null이면 안 된다.
     * @param expiresAt grant 만료 시각. null이면 안 되며 issuedAt 이후여야 한다.
     * @return 만료 전 재발급을 권장하는 절대 시각. 정상 입력에서는 null이 아니다.
     * @throws NullPointerException issuedAt 또는 expiresAt이 null일 때
     */
    private Instant calculateRenewAfter(Instant issuedAt, Instant expiresAt) {
        long lifetimeSeconds = expiresAt.getEpochSecond() - issuedAt.getEpochSecond();
        return issuedAt.plusSeconds(lifetimeSeconds * 4 / 5);
    }

    /**
     * 설정된 token secret으로 HMAC 서명 키를 만든다.
     *
     * <p>호출자/맥락: grant 발급과 introspection 파서 설정에서 JWT 서명 키가 필요할 때 호출한다.
     *
     * <p>책임/계약: external STT grant 전용 tokenSecret만 사용하고 introspection secret은 사용하지 않는다.
     *
     * <p>데이터 흐름: config.tokenSecret -> UTF-8 byte 배열 -> HMAC SecretKey.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 호출마다 새 SecretKey를 만들어 공유 상태를 변경하지 않는다.
     *
     * <p>예외: tokenSecret이 null이거나 HMAC-SHA 요구 길이를 만족하지 않으면 런타임 예외가 발생한다.
     *
     * <p>반환값: JWT 서명과 검증에 사용할 HMAC SecretKey. 정상 설정에서는 null이 아니다.
     *
     * <p>설명: tokenSecret은 grant JWT 자체를 보호한다. introspectionSecret은 endpoint 호출자 확인용이라
     * 여기에 쓰면 안 된다. 두 secret을 섞으면 외부 계약 경계가 흐려진다.
     *
     * @return JWT 서명과 검증에 사용할 HMAC SecretKey. 정상 설정에서는 null이 아니다.
     * @throws NullPointerException tokenSecret이 null일 때
     * @throws IllegalArgumentException tokenSecret이 HMAC-SHA 요구 길이를 만족하지 않을 때
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = config.getTokenSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
