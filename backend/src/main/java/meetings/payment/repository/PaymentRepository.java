package meetings.payment.repository;

import meetings.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 결제 엔티티에 대한 데이터 접근 리포지토리 인터페이스 / Repository interface for Payment entity.
 *
 * <p>
 * 맥락: 데이터베이스에서 결제 정보를 조회, 저장, 수정할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 데이터의 영속성 관리</li>
 *   <li>주문 ID 기반 결제 내역 조회</li>
 *   <li>PG 거래 식별자 기반 결제 정보 조회</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> PaymentRepository -> Database
 *
 * <p>
 * 부작용: 데이터베이스 I/O 발생
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long>, CustomPaymentRepository {

    /**
     * Finds payments by order ID.
     */
    List<Payment> findByOrderId(Long orderId);

    /**
     * Finds a payment by PG transaction ID.
     */
    Optional<Payment> findByPgTransactionId(String pgTransactionId);
}
