package meetings.global.event;

import lombok.Getter;
import meetings.global.enums.ResourceType;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.util.List;

/**
 * 주문 완료 및 리소스 지급 이벤트를 나타내는 클래스 / Event published when an order is fulfilled and resources should be granted to the company.
 * 
 * <p>
 * 맥락: 결제가 완료된 주문에 대해 실제 리소스(크레딧 등)를 지갑에 지급해야 할 때 발행됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>지급 대상 회사 및 주문 정보 유지</li>
 *   <li>지급할 리소스 목록(유형, 수량) 전달</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderPaymentListener -> OrderFulfilledEvent -> WalletFulfillmentListener -> Wallet Update
 *
 * <p>
 * 부작용: 이벤트 구독자(Wallet 도메인)에 의해 리소스가 실제로 지급됨
 */
@Getter
public class OrderFulfilledEvent extends ApplicationEvent {

    /** ID of the order that has been fulfilled */
    private final Long orderId;

    /** ID of the company that owns the wallet */
    private final Long companyId;

    /** List of resources to be granted (ResourceType and amount) */
    private final List<OrderResource> resources;

    /**
     * Create a new OrderFulfilledEvent.
     * 
     * @param source    The object on which the event initially occurred (never {@code null})
     * @param orderId   ID of the order that has been fulfilled
     * @param companyId ID of the company that owns the wallet
     * @param resources List of resources to be granted
     */
    public OrderFulfilledEvent(Object source, Long orderId, Long companyId, List<OrderResource> resources) {
        super(source);
        this.orderId = orderId;
        this.companyId = companyId;
        this.resources = resources;
    }

    /**
     * Represents a resource to be granted from an order item.
     * 
     * <p>
     * This class encapsulates the resource type and amount to be granted
     * to the company's wallet.
     */
    @Getter
    public static class OrderResource {
        /** Type of resource (CREDIT or STORAGE_BYTE) */
        private final ResourceType resourceType;

        /** Amount of resource to grant (for CREDIT: credit count, for STORAGE_BYTE: bytes) */
        private final BigDecimal amount;

        /**
         * Create a new OrderResource.
         * 
         * @param resourceType Type of resource (must not be null)
         * @param amount       Amount of resource to grant (must not be null, must be positive)
         */
        public OrderResource(ResourceType resourceType, BigDecimal amount) {
            this.resourceType = resourceType;
            this.amount = amount;
        }
    }
}
