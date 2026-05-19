package meetings.minutes.client.error;

/**
 * 외부 AI provider 실패를 저장/응답용 코드로 분류한다.
 *
 * <p>
 * 호출자/맥락: {@link GoogleGeminiErrorClassifier}가 Google Gemini HTTP 오류를 해석한 뒤
 * {@link AiProviderFailure}에 담아 비동기 회의록 파이프라인으로 전달한다.
 *
 * <p>
 * 책임/계약: public 상태 API와 DB의 {@code error_code}에는 이 enum 이름만 저장한다.
 * 사용자 안내 문구와 개발자 상세 문구는 {@link AiProviderFailure}가 따로 가진다.
 *
 * <p>
 * 설명: provider 원문 문자열을 그대로 노출하지 않기 위한 표준 코드다.
 * 새 코드는 사용자 메시지, 저장 필드, 테스트가 함께 정의될 때만 추가한다.
 */
public enum AiProviderErrorCode {
    /** Google Gemini 사용량 또는 billing quota가 소진된 실패다. */
    GOOGLE_GEMINI_QUOTA_EXHAUSTED,

    /** Google Gemini 요청량 제한에 걸렸으나 quota 상세가 없는 실패다. */
    GOOGLE_GEMINI_RATE_LIMITED,

    /** Google Gemini API key 또는 권한 설정 문제로 거부된 실패다. */
    GOOGLE_GEMINI_AUTH_FAILED,

    /** Google Gemini 요청 형식이나 입력 제한 위반으로 거부된 실패다. */
    GOOGLE_GEMINI_INVALID_REQUEST,

    /** Google Gemini 서비스 장애 또는 5xx 응답으로 인한 실패다. */
    GOOGLE_GEMINI_UNAVAILABLE,

    /** provider별 세부 분류가 불가능한 AI provider 공통 실패다. */
    AI_PROVIDER_FAILED
}
