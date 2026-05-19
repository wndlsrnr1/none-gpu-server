package meetings.stt.externalgrant;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.time.Duration;

/**
 * 외부 STT grant 발급과 검증에 필요한 설정값 묶음.
 *
 * <p>호출자/맥락: {@link ExternalSttGrantServiceImpl}과 {@link ExternalSttGrantTokenCodec}이 STT 전용 JWT
 * 발급, introspection 인증, TTL 계산에 사용한다.
 *
 * <p>책임/계약: 사용자 JWT 설정과 분리된 external STT grant secret, introspection secret, TTL만 보관한다.
 *
 * <p>데이터 흐름: Spring 설정 프로퍼티 -> 이 구성 객체 -> grant 서비스와 토큰 코덱.
 *
 * <p>부작용: 없음. 설정값을 읽기 전용으로 보관한다.
 *
 * <p>스레드 안전성: 모든 필드가 final이며 bean 생성 후 값이 바뀌지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. 잘못된 secret 길이는 JWT 서명 키 생성 시점에 드러난다.
 *
 * <p>반환값: Spring configuration bean으로 주입되는 설정 컨테이너다.
 *
 * <p>설명: Grant는 외부 STT 서버에 주는 짧은 권한 표이다. token secret은 JWT 서명에 쓴다.
 * introspection secret은 외부 서버 호출자를 확인한다.
 */
@Configuration
@Getter
public class ExternalSttGrantConfig {

    private static final String DEFAULT_TOKEN_SECRET = "external-stt-token-secret-change-this-in-production-32-bytes";
    private static final String DEFAULT_INTROSPECTION_SECRET = "external-stt-introspection-secret-change-this";

    private final String tokenSecret;
    private final String introspectionSecret;
    private final Long realtimeTtlMinutes;
    private final Long asyncTtlMinutes;
    private final boolean devBypassEnabled;
    private final String devBypassMarker;

    /**
     * 외부 STT grant 설정 객체를 생성한다.
     *
     * <p>호출자/맥락: Spring 컨테이너가 애플리케이션 시작 시 생성자 주입으로 호출한다.
     *
     * <p>책임/계약: {@code external-stt.*} 프로퍼티를 STT grant 전용 설정으로 보관한다.
     *
     * <p>데이터 흐름: {@code external-stt.*} 프로퍼티 -> 생성자 인자 -> 읽기 전용 필드.
     *
     * <p>부작용: 없음. 프로퍼티 값을 필드에 할당한다.
     *
     * <p>스레드 안전성: 생성 시점에 값이 고정되며 이후 공유 상태를 변경하지 않는다.
     *
     * <p>예외: 생성자 자체는 검증 예외를 던지지 않는다. 짧은 tokenSecret은 JWT 서명 시점에 실패할 수 있다.
     *
     * <p>반환값: 없음.
     *
     * <p>설명: 두 secret은 목적이 다르다. token secret은 grant 서명에 쓰이고, introspection secret은
     * endpoint 호출자를 가린다. TTL 값은 분 단위 설정이다.
     *
     * @param tokenSecret 외부 STT grant JWT 서명 비밀키. null이면 안 되며 HMAC-SHA에 충분한 길이가 필요하다.
     * @param introspectionSecret introspection endpoint 호출자 검증 비밀키. null이거나 blank이면 안 된다.
     * @param realtimeTtlMinutes realtime grant 만료 시간(분). null이면 안 되며 양수여야 한다.
     * @param asyncTtlMinutes async grant 만료 시간(분). null이면 안 되며 양수여야 한다.
     */
    @Autowired
    public ExternalSttGrantConfig(
            @Value("${external-stt.token.secret:" + DEFAULT_TOKEN_SECRET + "}") String tokenSecret,
            @Value("${external-stt.introspection.secret:" + DEFAULT_INTROSPECTION_SECRET + "}") String introspectionSecret,
            @Value("${external-stt.token.realtime-ttl-minutes:10}") Long realtimeTtlMinutes,
            @Value("${external-stt.token.async-ttl-minutes:15}") Long asyncTtlMinutes,
            @Value("${external-stt.dev-bypass.enabled:false}") boolean devBypassEnabled,
            @Value("${external-stt.dev-bypass.marker:dev-stt-marker-example}") String devBypassMarker,
            Environment environment) {
        this(tokenSecret, introspectionSecret, realtimeTtlMinutes, asyncTtlMinutes, devBypassEnabled, devBypassMarker);
        validateProductionSecrets(environment);
    }

    public ExternalSttGrantConfig(
            String tokenSecret,
            String introspectionSecret,
            Long realtimeTtlMinutes,
            Long asyncTtlMinutes) {
        this(tokenSecret, introspectionSecret, realtimeTtlMinutes, asyncTtlMinutes, false, "dev-stt-marker-example");
    }

    public ExternalSttGrantConfig(
            String tokenSecret,
            String introspectionSecret,
            Long realtimeTtlMinutes,
            Long asyncTtlMinutes,
            Environment environment) {
        this(tokenSecret, introspectionSecret, realtimeTtlMinutes, asyncTtlMinutes);
        validateProductionSecrets(environment);
    }

    public ExternalSttGrantConfig(
            String tokenSecret,
            String introspectionSecret,
            Long realtimeTtlMinutes,
            Long asyncTtlMinutes,
            boolean devBypassEnabled,
            String devBypassMarker) {
        this.tokenSecret = tokenSecret;
        this.introspectionSecret = introspectionSecret;
        this.realtimeTtlMinutes = realtimeTtlMinutes;
        this.asyncTtlMinutes = asyncTtlMinutes;
        this.devBypassEnabled = devBypassEnabled;
        this.devBypassMarker = devBypassMarker;
    }

    /**
     * realtime STT grant TTL을 {@link Duration}으로 반환한다.
     *
     * <p>호출자/맥락: realtime grant 발급 시 만료 시각을 계산하기 위해 서비스 계층에서 호출한다.
     *
     * <p>책임/계약: 분 단위 설정값을 {@link Duration}으로 변환한다.
     *
     * <p>데이터 흐름: realtimeTtlMinutes 필드 -> Duration.ofMinutes -> 발급 만료 시각 계산.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 읽기 전용 필드만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: realtimeTtlMinutes가 null이면 {@link NullPointerException}이 발생할 수 있다.
     *
     * <p>반환값: realtime grant TTL. 정상 설정에서는 null이 아니다.
     *
     * <p>설명: TTL은 token이 살아 있는 시간이다. realtime은 긴 회의 중에도 짧은 grant를 반복 발급한다.
     * 이 값이 재연결과 장시간 회의의 갱신 주기를 정한다.
     *
     * @return realtime grant TTL. 정상 설정에서는 null이 아니다.
     * @throws NullPointerException realtimeTtlMinutes가 null일 때
     */
    public Duration getRealtimeTtl() {
        return Duration.ofMinutes(realtimeTtlMinutes);
    }

    /**
     * async STT grant TTL을 {@link Duration}으로 반환한다.
     *
     * <p>호출자/맥락: async grant 발급 시 만료 시각을 계산하기 위해 서비스 계층에서 호출한다.
     *
     * <p>책임/계약: 분 단위 설정값을 {@link Duration}으로 변환한다.
     *
     * <p>데이터 흐름: asyncTtlMinutes 필드 -> Duration.ofMinutes -> 발급 만료 시각 계산.
     *
     * <p>부작용: 없음.
     *
     * <p>스레드 안전성: 읽기 전용 필드만 사용해 공유 상태를 변경하지 않는다.
     *
     * <p>예외: asyncTtlMinutes가 null이면 {@link NullPointerException}이 발생할 수 있다.
     *
     * <p>반환값: async grant TTL. 정상 설정에서는 null이 아니다.
     *
     * <p>설명: async grant는 배치 STT 작업 식별자와 함께 쓰인다. 작업 상태 저장은 {@code MinutesAsyncJob}이
     * 계속 맡는다. 이 값은 grant 만료 시간만 정한다.
     *
     * @return async grant TTL. 정상 설정에서는 null이 아니다.
     * @throws NullPointerException asyncTtlMinutes가 null일 때
     */
    public Duration getAsyncTtl() {
        return Duration.ofMinutes(asyncTtlMinutes);
    }

    private void validateProductionSecrets(Environment environment) {
        if (!requiresProductionSecrets(environment)) {
            return;
        }

        requireConfiguredSecret("EXTERNAL_STT_TOKEN_SECRET", tokenSecret, DEFAULT_TOKEN_SECRET);
        requireConfiguredSecret(
                "EXTERNAL_STT_INTROSPECTION_SECRET",
                introspectionSecret,
                DEFAULT_INTROSPECTION_SECRET);
    }

    private boolean requiresProductionSecrets(Environment environment) {
        if (environment == null) {
            return false;
        }

        for (String profile : environment.getActiveProfiles()) {
            if ("docker".equals(profile) || "prod".equals(profile) || "production".equals(profile)) {
                return true;
            }
        }
        return false;
    }

    private void requireConfiguredSecret(String environmentName, String value, String placeholder) {
        if (value == null || value.isBlank() || placeholder.equals(value)) {
            throw new IllegalStateException(
                    "%s must be configured with a non-placeholder value for external STT grants."
                            .formatted(environmentName));
        }
    }
}
