package meetings.stt.externalgrant.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.stt.externalgrant.ExternalSttGrantIssueDto;

import java.time.Instant;

/**
 * realtime 외부 STT grant 발급 응답 DTO.
 *
 * <p>호출자/맥락: controller가 {@link ExternalSttGrantIssueDto}를 HTTP 응답 body로 변환할 때 사용한다.
 *
 * <p>책임/계약: 외부 STT 서버에 넘길 grant token과 만료/재발급 권장 시각만 응답한다.
 *
 * <p>데이터 흐름: service DTO -> response DTO -> {@code RestResponse.body}.
 *
 * <p>부작용: 없음.
 *
 * <p>스레드 안전성: 모든 필드가 final이며 생성 후 변경되지 않는다.
 *
 * <p>예외: 타입 자체는 예외를 던지지 않는다. 변환 메서드의 null 입력 실패는 메서드 JavaDoc을 따른다.
 *
 * <p>반환값: HTTP 응답 body로 직렬화되는 DTO이며 정상 응답에서는 모든 필드가 null이 아니다.
 *
 * <p>설명: externalSttToken은 외부 STT 서버로 넘길 짧은 token이다. expiresAt 전에는 사용할 수 있고,
 * renewAfter 이후에는 재발급을 시도하는 편이 좋다. 응답에는 userId와 companyId를 넣지 않는다.
 */
@Getter
@Builder
public class ExternalSttGrantIssueResponse {

    /** 외부 STT 서버에 전달할 grant token. */
    private final String externalSttToken;

    /** grant가 만료되는 절대 시각. */
    private final Instant expiresAt;

    /** realtime 연결 유지를 위해 재발급을 권장하는 절대 시각. */
    private final Instant renewAfter;

    /**
     * 서비스 DTO를 HTTP 응답 DTO로 변환한다.
     *
     * <p>호출자/맥락: {@code ExternalSttGrantController}가 service 결과를 client-facing schema로 바꿀 때 호출한다.
     *
     * <p>책임/계약: service DTO의 public grant 응답 필드만 response DTO로 복사한다.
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
     * <p>설명: 이 변환은 모양만 바꾼다. token 값이나 만료 시각은 다시 계산하지 않는다. 외부 계약을 controller
     * model에 고정하기 위한 단계다.
     *
     * @param dto 서비스 계층 grant 발급 결과. null이면 안 된다.
     * @return HTTP 응답 DTO. 정상 입력에서는 null이 아니다.
     * @throws NullPointerException dto가 null일 때
     */
    public static ExternalSttGrantIssueResponse of(ExternalSttGrantIssueDto dto) {
        return ExternalSttGrantIssueResponse.builder()
                .externalSttToken(dto.getExternalSttToken())
                .expiresAt(dto.getExpiresAt())
                .renewAfter(dto.getRenewAfter())
                .build();
    }
}
