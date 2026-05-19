package meetings.global.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 주문 상태를 나타내는 열거형 / Enum representing order status in the system.
 * 
 * <p>
 * 맥락: 주문의 생성부터 완료, 취소, 실패까지의 전체 생명주기 상태를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문의 현재 진행 상태 표현</li>
 *   <li>상태별 문자열 값 유지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Order Entity -> OrderStatus -> Client/Service Logic
 *
 * <p>
 * 부작용: 주문 처리 로직의 흐름 제어 (상태 머신 역할)
 */
@Getter
@RequiredArgsConstructor
public enum OrderStatus {

    /**
     * Pending status.
     * 
     * <p>
     * Order has been created but payment has not been completed yet.
     * This is the initial status when an order is first created.
     */
    PENDING("pending"),

    /**
     * Paid status.
     * 
     * <p>
     * Payment has been successfully processed for this order.
     * The order is ready to be fulfilled.
     */
    PAID("paid"),

    /**
     * Fulfilled status.
     * 
     * <p>
     * Order has been fulfilled and resources have been granted to the user.
     * This is the final success state for an order.
     */
    FULFILLED("fulfilled"),

    /**
     * Cancelled status.
     * 
     * <p>
     * Order has been cancelled before completion.
     * The order cannot be processed further.
     */
    CANCELLED("cancelled"),

    /**
     * Failed status.
     * 
     * <p>
     * Order processing failed due to an error.
     * Error details are stored for tracking.
     */
    FAILED("failed");

    /** String value of the order status. */
    private final String value;
}