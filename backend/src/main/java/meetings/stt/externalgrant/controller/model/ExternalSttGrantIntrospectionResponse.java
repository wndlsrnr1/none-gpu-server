package meetings.stt.externalgrant.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.stt.externalgrant.ExternalSttGrantIntrospectionDto;

import java.time.Instant;

/**
 * 외부 STT grant introspection 응답 DTO.
 *
 * <p>호출자/맥락: controller가 token 검증 결과를 외부 STT 서버가 이해할 수 있는 HTTP 응답 body로 변환한다.
 *
 * <p>책임/계약: active 여부와 STT scope, sessionId, async job ID, 만료 시각만 외부로 노출한다.
 *
 * <p>데이터 흐름: service introspection DTO -> response DTO -> {@code RestResponse.body}.
 *
 * <p>부작용: 없음.
 *
 * <p>스레드 안전성: 모든 필드가 final이며 생성 후 변경되지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. 변환 메서드의 null 입력 실패는 메서드 JavaDoc을 따른다.
 *
 * <p>반환값: HTTP 응답 body로 직렬화되는 DTO이며 inactive일 때 세부 필드는 null일 수 있다.
 *
 * <p>설명: active=false이면 나머지 값은 null일 수 있다. active=true이면 scope와 sessionId를 보고 외부 STT
 * 서버가 요청을 허용한다. userId와 companyId는 노출하지 않는다.
 */
@Getter
@Builder
public class ExternalSttGrantIntrospectionResponse {

    /** token이 현재 유효한지 여부. */
    private final boolean active;

    /** 허용된 STT 권한 범위. */
    private final String scope;

    /** STT 대상 회의 세션 ID. */
    private final Long sessionId;

    /** async grant에만 포함되는 회의록 비동기 작업 ID. */
    private final Long minutesAsyncJobId;

    /** token 만료 시각. */
    private final Instant expiresAt;

    /**
     * 서비스 introspection DTO를 HTTP 응답 DTO로 변환한다.
     *
     * <p>호출자/맥락: {@code ExternalSttGrantController}가 service 결과를 외부 STT 서버 응답 schema로 바꿀 때
     * 호출한다.
     *
     * <p>책임/계약: service DTO의 공개 가능한 필드만 response DTO로 복사한다.
     *
     * <p>데이터 흐름: service DTO 필드 -> response DTO 동일 필드.
     *
     * <p>부작용: 없음. 새 response DTO만 생성한다.
     *
     * <p>스레드 안전성: 지역 값으로 새 객체를 만들어 공유 상태를 변경하지 않는다.
     *
     * <p>예외: dto가 null이면 {@link NullPointerException}이 발생할 수 있다.
     *
     * <p>반환값: HTTP 응답 DTO. 정상 입력에서는 null이 아니다.
     *
     * <p>설명: 검증을 다시 하지 않는다. service가 계산한 active 상태를 그대로 옮긴다. 외부 노출 필드가 늘어나지
     * 않도록 변환 지점을 분리한다.
     *
     * @param dto 서비스 계층 introspection 결과. null이면 안 된다.
     * @return HTTP 응답 DTO. 정상 입력에서는 null이 아니다.
     * @throws NullPointerException dto가 null일 때
     */
    public static ExternalSttGrantIntrospectionResponse of(ExternalSttGrantIntrospectionDto dto) {
        return ExternalSttGrantIntrospectionResponse.builder()
                .active(dto.isActive())
                .scope(dto.getScope())
                .sessionId(dto.getSessionId())
                .minutesAsyncJobId(dto.getMinutesAsyncJobId())
                .expiresAt(dto.getExpiresAt())
                .build();
    }
}
