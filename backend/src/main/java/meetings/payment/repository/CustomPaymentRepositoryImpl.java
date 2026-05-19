package meetings.payment.repository;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import meetings.payment.entity.Payment;
import meetings.payment.entity.QPayment;
import meetings.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static meetings.payment.entity.QPayment.payment;

/**
 * QueryDSL을 사용한 CustomPaymentRepository의 구현체 / Implementation of CustomPaymentRepository using QueryDSL.
 *
 * <p>
 * 맥락: EntityManager와 JPAQueryFactory를 사용하여 실제 데이터베이스 업데이트 로직을 수행합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>벌크 업데이트 쿼리 실행 및 결과 반영</li>
 *   <li>영속성 컨텍스트 동기화 (flush/clear)를 통한 데이터 일관성 보장</li>
 *   <li>PENDING 상태의 결제 정보 최초 저장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> CustomPaymentRepositoryImpl -> QueryDSL -> Database
 *
 * <p>
 * 부작용: 데이터베이스 레코드 생성 및 상태 업데이트, 영속성 컨텍스트 초기화
 */
@Repository
public class CustomPaymentRepositoryImpl extends QuerydslRepositorySupport implements CustomPaymentRepository {

    private final JPAQueryFactory queryFactory;
    private final EntityManager entityManager;

    public CustomPaymentRepositoryImpl(JPAQueryFactory queryFactory, EntityManager entityManager) {
        super(Payment.class);
        this.queryFactory = queryFactory;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Payment createPendingPayment(Long orderId, BigDecimal amount, String pgProvider) {
        Payment newPayment = Payment.builder()
                .orderId(orderId)
                .amount(amount)
                .status(PaymentStatus.PENDING)
                .pgProvider(pgProvider)
                .build();

        entityManager.persist(newPayment);
        return newPayment;
    }

    @Override
    @Transactional
    public void updateToAwaitingCallback(Long paymentId, String pgTransactionId, String metadata) {
        queryFactory.update(payment)
                .set(payment.status, PaymentStatus.AWAITING_CALLBACK)
                .set(payment.pgTransactionId, pgTransactionId)
                .set(payment.metadata, metadata)
                .where(payment.id.eq(paymentId))
                .execute();

        entityManager.flush();
        entityManager.clear();
    }

    @Override
    @Transactional
    public void updateToSuccess(Long paymentId, String pgTransactionId, String metadata) {
        queryFactory.update(payment)
                .set(payment.status, PaymentStatus.SUCCESS)
                .set(payment.pgTransactionId, pgTransactionId)
                .set(payment.metadata, metadata)
                .where(payment.id.eq(paymentId))
                .execute();

        // Clear persistence context to ensure subsequent reads get fresh data
        entityManager.flush();
        entityManager.clear();
    }

    @Override
    @Transactional
    public void updateToFailed(Long paymentId, String metadata) {
        queryFactory.update(payment)
                .set(payment.status, PaymentStatus.FAILED)
                .set(payment.metadata, metadata)
                .where(payment.id.eq(paymentId))
                .execute();

        entityManager.flush();
        entityManager.clear();
    }

    @Override
    @Transactional
    public void updateToCancelled(Long paymentId, String metadata) {
        queryFactory.update(payment)
                .set(payment.status, PaymentStatus.CANCELLED)
                .set(payment.metadata, metadata)
                .where(payment.id.eq(paymentId))
                .execute();

        entityManager.flush();
        entityManager.clear();
    }
}
