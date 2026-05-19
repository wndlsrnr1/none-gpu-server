package meetings.stt.externalgrant;

import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.repository.SessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;

/**
 * 외부 STT grant 발급과 introspection을 실제로 수행하는 서비스 구현체.
 *
 * <p>호출자/맥락: realtime grant controller와 내부 async STT 흐름이 이 서비스를 통해 외부 STT grant를 얻는다.
 *
 * <p>책임/계약:
 * <ul>
 *   <li>사용자의 ACTIVE membership 회사 조회</li>
 *   <li>세션 존재 여부와 세션 회사 접근 권한 확인</li>
 *   <li>외부 STT 서버 introspection secret 검증</li>
 * </ul>
 *
 * <p>데이터 흐름: HTTP 인증 사용자/내부 job 정보 -> session 권한 검증 -> token codec -> grant DTO.
 *
 * <p>부작용: DB 변경 없음. membership과 session 조회만 수행한다.
 *
 * <p>스레드 안전성: final 협력 객체와 호출 단위 지역 값만 사용하므로 공유 가변 상태를 변경하지 않는다.
 *
 * <p>예외: public 메서드의 권한, 입력, secret 검증 실패는 {@link ClientException}으로 표현한다.
 *
 * <p>반환값: public 메서드가 grant 발급 DTO 또는 introspection DTO를 반환한다.
 *
 * <p>설명: STT grant 정책의 중심 구현체다. accounts는 사용자의 회사만 알려준다. STT 계층이 sessionId 접근
 * 가능성을 판단하며 refresh token은 외부로 보내지 않는다.
 */
@Service
public class ExternalSttGrantServiceImpl implements ExternalSttGrantService {

    private static final String REALTIME_SCOPE = "stt:realtime";
    private static final String ASYNC_SCOPE = "stt:async";
    private static final String DEV_BYPASS_ASYNC_TOKEN_SUFFIX = "-async";
    private static final Long DEV_BYPASS_CONTEXT_ID = 1L;

    private final ExternalSttGrantTokenCodec tokenCodec;
    private final MembershipQueryService membershipQueryService;
    private final SessionRepository sessionRepository;
    private final ExternalSttGrantConfig config;
    private final Clock clock;

    /**
     * 운영용 시스템 시계를 사용하는 외부 STT grant 서비스를 생성한다.
     *
     * <p>호출자/맥락: Spring 컨테이너가 controller와 내부 서비스에 주입할 bean을 만들 때 호출한다.
     *
     * <p>책임/계약: 운영에서는 UTC 시스템 시계를 사용해 grant 만료 시각을 계산한다.
     *
     * <p>데이터 흐름: token codec, membership query, session repository, config -> 서비스 필드.
     *
     * <p>부작용: 없음. 협력 객체 참조만 보관한다.
     *
     * <p>스레드 안전성: 생성 후 필드가 바뀌지 않아 singleton bean으로 공유해도 안전하다.
     *
     * <p>예외: 생성자 자체는 검증 예외를 던지지 않는다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: 생성자는 필요한 협력 객체만 받는다. 실제 권한 검증은 메서드 호출 시점에 수행된다. 테스트에서는
     * 고정 Clock 생성자를 사용한다.
     *
     * @param tokenCodec STT grant JWT 발급과 검증 담당 객체. null이면 안 된다.
     * @param membershipQueryService 사용자 ACTIVE membership 회사 조회 서비스. null이면 안 된다.
     * @param sessionRepository 세션 존재와 회사 소속 확인 repository. null이면 안 된다.
     * @param config 외부 STT grant 설정. null이면 안 된다.
     */
    @Autowired
    public ExternalSttGrantServiceImpl(
            ExternalSttGrantTokenCodec tokenCodec,
            MembershipQueryService membershipQueryService,
            SessionRepository sessionRepository,
            ExternalSttGrantConfig config) {
        this(tokenCodec, membershipQueryService, sessionRepository, config, Clock.systemUTC());
    }

    /**
     * 테스트 가능한 시계를 주입받는 외부 STT grant 서비스를 생성한다.
     *
     * <p>호출자/맥락: 단위 테스트에서 만료 시각을 고정하기 위해 사용한다.
     *
     * <p>책임/계약: 외부에서 전달한 {@link Clock}으로 만료 시각 계산을 재현 가능하게 만든다.
     *
     * <p>데이터 흐름: token codec, membership query, session repository, config, clock -> 서비스 필드.
     *
     * <p>부작용: 없음. 협력 객체 참조만 보관한다.
     *
     * <p>스레드 안전성: 생성 후 필드가 바뀌지 않아 공유해도 안전하다.
     *
     * <p>예외: 생성자 자체는 검증 예외를 던지지 않는다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: Clock을 고정하면 테스트가 실행 시간에 의존하지 않는다. 운영에서는 public 생성자를 사용하고,
     * 이 생성자는 같은 패키지 테스트에서 직접 사용한다.
     *
     * @param tokenCodec STT grant JWT 발급과 검증 담당 객체. null이면 안 된다.
     * @param membershipQueryService 사용자 ACTIVE membership 회사 조회 서비스. null이면 안 된다.
     * @param sessionRepository 세션 존재와 회사 소속 확인 repository. null이면 안 된다.
     * @param config 외부 STT grant 설정. null이면 안 된다.
     * @param clock 만료 시각 계산에 사용할 기준 시계. null이면 안 된다.
     */
    ExternalSttGrantServiceImpl(
            ExternalSttGrantTokenCodec tokenCodec,
            MembershipQueryService membershipQueryService,
            SessionRepository sessionRepository,
            ExternalSttGrantConfig config,
            Clock clock) {
        this.tokenCodec = tokenCodec;
        this.membershipQueryService = membershipQueryService;
        this.sessionRepository = sessionRepository;
        this.config = config;
        this.clock = clock;
    }

    /**
     * realtime STT 연결용 외부 grant를 발급한다.
     *
     * <p>호출자/맥락: 사용자가 realtime STT 연결 또는 재연결을 위해
     * {@code POST /api/v1/stt/external-grants/realtime}을 호출할 때 실행된다.
     *
     * <p>책임/계약: 같은 회사 ACTIVE membership 사용자의 세션에만 realtime grant를 발급한다.
     *
     * <p>데이터 흐름: userId/sessionId -> membership/session 권한 검증 -> realtime grant JWT 발급.
     *
     * <p>부작용: DB 변경 없음. 읽기 전용 트랜잭션에서 membership과 session을 조회한다.
     *
     * <p>스레드 안전성: 호출 단위 지역 값과 불변 협력 객체만 사용한다.
     *
     * <p>예외: 세션이 없으면 NOT_FOUND, 활성 멤버십이 없으면 UNAUTHORIZED, 회사가 다르면 FORBIDDEN
     * {@link ClientException}이 발생한다.
     *
     * <p>반환값: realtime STT grant 발급 결과. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: 같은 회사 ACTIVE membership이면 grant가 발급된다. 긴 회의는 이 메서드를 반복 호출해 새 grant를
     * 받는다. refresh token은 이 흐름에 들어오지 않는다.
     *
     * @param userId 요청 사용자 ID. null이면 안 된다.
     * @param sessionId realtime STT 대상 세션 ID. null이면 BAD_REQUEST가 발생한다.
     * @return realtime STT grant 발급 결과. 정상 응답에서는 null이 아니다.
     * @throws ClientException 세션이 없거나, 활성 멤버십이 없거나, 회사 접근 권한이 없을 때
     */
    @Override
    @Transactional(readOnly = true)
    public ExternalSttGrantIssueDto issueRealtimeGrant(Long userId, Long sessionId) {
        validateSessionAccess(userId, sessionId);
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(config.getRealtimeTtl());
        String devBypassToken = getDevBypassToken();
        if (devBypassToken != null) {
            return issueDevBypassGrant(devBypassToken, issuedAt, expiresAt);
        }
        return tokenCodec.issueRealtimeGrant(sessionId, expiresAt);
    }

    /**
     * async STT 내부 흐름용 외부 grant를 발급한다.
     *
     * <p>호출자/맥락: 외부 async STT 서버가 grant 수신 계약을 제공한 뒤, backend outbound 흐름에서 사용할 내부
     * 계약이다.
     *
     * <p>책임/계약: async job ID와 session ID가 모두 있어야 async scope grant를 발급한다.
     *
     * <p>데이터 흐름: minutesAsyncJobId/sessionId -> async TTL 계산 -> async grant JWT 발급.
     *
     * <p>부작용: DB 변경 없음. Redis나 새 job 상태 저장소를 만들지 않는다.
     *
     * <p>스레드 안전성: 호출 단위 지역 값과 불변 협력 객체만 사용한다.
     *
     * <p>예외: job ID 또는 session ID가 없으면 BAD_REQUEST {@link ClientException}이 발생한다.
     *
     * <p>반환값: async STT grant 발급 결과. 정상 응답에서는 null이 아니다.
     *
     * <p>설명: async grant는 public 사용자 endpoint로 열지 않는다. 작업 상태의 기준은 계속 MinutesAsyncJob이다.
     * 여기서는 외부 서버가 확인할 짧은 권한 표만 만든다.
     *
     * @param minutesAsyncJobId async 회의록 작업 ID. null이면 BAD_REQUEST가 발생한다.
     * @param sessionId async STT 대상 세션 ID. null이면 BAD_REQUEST가 발생한다.
     * @return async STT grant 발급 결과. 정상 응답에서는 null이 아니다.
     * @throws ClientException job ID 또는 session ID가 없을 때
     */
    @Override
    public ExternalSttGrantIssueDto issueAsyncGrant(Long minutesAsyncJobId, Long sessionId) {
        if (minutesAsyncJobId == null || sessionId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Async STT grant requires job and session identifiers.");
        }
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(config.getAsyncTtl());
        String devBypassToken = getDevBypassToken();
        if (devBypassToken != null) {
            return issueDevBypassGrant(devBypassToken + DEV_BYPASS_ASYNC_TOKEN_SUFFIX, issuedAt, expiresAt);
        }
        return tokenCodec.issueAsyncGrant(minutesAsyncJobId, sessionId, expiresAt);
    }

    /**
     * 외부 STT 서버의 introspection 요청을 검증하고 token 상태를 반환한다.
     *
     * <p>호출자/맥락: 외부 STT 서버가 {@code X-External-Stt-Secret}와 token을 보내 introspection endpoint를
     * 호출할 때 실행된다.
     *
     * <p>책임/계약: secret이 맞는 호출자에게만 token introspection 결과를 반환한다.
     *
     * <p>데이터 흐름: integrationSecret/token -> constant-time secret 비교 -> token codec introspection.
     *
     * <p>부작용: 없음. token 저장소, revoke 목록, callback 상태를 조회하지 않는다.
     *
     * <p>스레드 안전성: 호출 단위 지역 값과 불변 협력 객체만 사용한다.
     *
     * <p>예외: integration secret이 없거나 일치하지 않으면 UNAUTHORIZED {@link ClientException}이 발생한다.
     *
     * <p>반환값: token introspection 결과. token이 잘못되면 active=false DTO가 반환된다.
     *
     * <p>설명: secret이 틀리면 호출자 인증 실패로 401을 낸다. secret이 맞고 token만 틀리면 active=false로
     * 응답한다. 호출자 검증과 token 검증을 분리한다.
     *
     * @param integrationSecret 외부 STT 서버 인증용 secret. null 또는 blank이면 실패한다.
     * @param token 검사할 external STT grant JWT. null 또는 blank이면 inactive 결과가 된다.
     * @return token introspection 결과. 정상 응답에서는 null이 아니다.
     * @throws ClientException integration secret이 없거나 일치하지 않을 때
     */
    @Override
    public ExternalSttGrantIntrospectionDto introspect(String integrationSecret, String token) {
        if (!matchesIntegrationSecret(integrationSecret)) {
            throw new ClientException(ErrorCode.UNAUTHORIZED, "Invalid external STT introspection secret.");
        }
        ExternalSttGrantIntrospectionDto devBypassResult = introspectDevBypass(token);
        if (devBypassResult != null) {
            return devBypassResult;
        }
        return tokenCodec.introspect(token);
    }

    /**
     * realtime grant 발급 전에 세션 존재와 회사 접근 권한을 확인한다.
     *
     * <p>호출자/맥락: {@link #issueRealtimeGrant(Long, Long)}가 token 발급 전에 호출한다.
     *
     * <p>책임/계약: sessionId가 존재하고 요청 사용자의 ACTIVE membership 회사와 세션 회사가 같아야 한다.
     *
     * <p>데이터 흐름: userId/sessionId -> session 존재 조회 -> membership 회사 조회 -> session 회사 조회.
     *
     * <p>부작용: DB 변경 없음. repository와 membership query 조회만 수행한다.
     *
     * <p>스레드 안전성: 호출 단위 지역 값만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: sessionId가 null이면 BAD_REQUEST, 세션이 없으면 NOT_FOUND, membership이 없으면
     * UNAUTHORIZED, 회사가 다르면 FORBIDDEN {@link ClientException}이 발생한다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: 세션 ID만으로 grant를 만들면 안 된다. 먼저 회사 경계를 확인해야 한다. createdBy가 아니라
     * 현재 회사 기준으로 접근을 판단한다.
     *
     * @param userId 요청 사용자 ID. null이면 안 된다.
     * @param sessionId 검증할 세션 ID. null이면 BAD_REQUEST가 발생한다.
     * @throws ClientException 세션이 없거나, 활성 멤버십이 없거나, 세션 회사가 다를 때
     */
    private void validateSessionAccess(Long userId, Long sessionId) {
        if (sessionId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Session id is required.");
        }
        if (!sessionRepository.existsById(sessionId)) {
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Session not found. sessionId=%s".formatted(sessionId));
        }

        Long companyId = membershipQueryService.getCompanyIdFromUser(userId);
        if (!sessionRepository.existsByIdAndCompany_Id(sessionId, companyId)) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Session company does not match user's company. sessionId=%s, userId=%s"
                            .formatted(sessionId, userId));
        }
    }

    private ExternalSttGrantIntrospectionDto introspectDevBypass(String token) {
        if (!config.isDevBypassEnabled() || token == null || token.isBlank()) {
            return null;
        }

        String marker = config.getDevBypassMarker();
        if (marker == null || marker.isBlank()) {
            return null;
        }

        String asyncMarker = marker + DEV_BYPASS_ASYNC_TOKEN_SUFFIX;
        if (token.equals(asyncMarker)) {
            return ExternalSttGrantIntrospectionDto.active(
                    ASYNC_SCOPE,
                    DEV_BYPASS_CONTEXT_ID,
                    DEV_BYPASS_CONTEXT_ID,
                    clock.instant().plus(config.getAsyncTtl()));
        }

        if (token.equals(marker)) {
            return ExternalSttGrantIntrospectionDto.active(
                    REALTIME_SCOPE,
                    DEV_BYPASS_CONTEXT_ID,
                    null,
                    clock.instant().plus(config.getRealtimeTtl()));
        }
        return null;
    }

    private String getDevBypassToken() {
        if (!config.isDevBypassEnabled()) {
            return null;
        }

        String marker = config.getDevBypassMarker();
        if (marker == null || marker.isBlank()) {
            return null;
        }
        return marker;
    }

    private ExternalSttGrantIssueDto issueDevBypassGrant(String token, Instant issuedAt, Instant expiresAt) {
        return ExternalSttGrantIssueDto.builder()
                .externalSttToken(token)
                .expiresAt(expiresAt)
                .renewAfter(calculateRenewAfter(issuedAt, expiresAt))
                .build();
    }

    private Instant calculateRenewAfter(Instant issuedAt, Instant expiresAt) {
        long lifetimeSeconds = expiresAt.getEpochSecond() - issuedAt.getEpochSecond();
        return issuedAt.plusSeconds(lifetimeSeconds * 4 / 5);
    }

    /**
     * 외부 STT 서버 인증 secret이 설정값과 일치하는지 비교한다.
     *
     * <p>호출자/맥락: {@link #introspect(String, String)}가 token 검증을 시작하기 전에 호출한다.
     *
     * <p>책임/계약: null 또는 blank secret은 실패로 보고, 정상 값은 constant-time 비교로 확인한다.
     *
     * <p>데이터 흐름: request header secret -> UTF-8 byte 배열 -> 설정 secret byte 배열과 비교 -> boolean.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 지역 byte 배열만 생성하므로 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 없음. 잘못된 입력은 false로 반환한다.
     *
     * <p>반환값: secret이 일치하면 true, 없거나 다르면 false.
     *
     * <p>설명: 이 secret은 token 서명키가 아니다. introspection endpoint 호출자를 가리는 값이다.
     * 비교 실패는 token 검증 실패와 구분해 401로 이어진다.
     *
     * @param integrationSecret 요청 header로 받은 외부 STT 서버 인증 secret. null 또는 blank일 수 있다.
     * @return 설정값과 일치하면 true, 아니면 false.
     */
    private boolean matchesIntegrationSecret(String integrationSecret) {
        if (integrationSecret == null || integrationSecret.isBlank()) {
            return false;
        }

        byte[] expected = config.getIntrospectionSecret().getBytes(StandardCharsets.UTF_8);
        byte[] actual = integrationSecret.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }
}
