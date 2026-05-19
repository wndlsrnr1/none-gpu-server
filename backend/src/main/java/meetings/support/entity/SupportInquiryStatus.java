package meetings.support.entity;

/**
 * 1:1 문의 처리 상태.
 *
 * <p>
 * 호출자/맥락: {@link SupportInquiry} 엔티티와 응답 DTO가 문의 답변 여부를 표현할 때 사용한다.
 *
 * <p>
 * 아주 친절한 설명: PENDING은 답변 대기 상태를 의미한다. ANSWERED는 관리자가 답변을 등록한 상태다.
 * 화면은 이 값으로 상태 배지를 표시한다.
 */
public enum SupportInquiryStatus {
    PENDING,
    ANSWERED
}
