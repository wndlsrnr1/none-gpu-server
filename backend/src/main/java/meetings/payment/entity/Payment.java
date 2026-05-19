package meetings.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import meetings.payment.enums.PaymentStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 결제 거래 정보를 나타내는 엔티티 클래스 / Payment entity representing a payment transaction.
 * 
 * <p>
 * 맥락: 결제 내역, 상태, PG사 연동 정보 등을 데이터베이스에 저장하기 위한 객체입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 금액, 주문 ID, PG 거래 ID 등 핵심 데이터 유지</li>
 *   <li>주문 도메인과는 ID(orderId)를 통해서만 약하게 결합</li>
 *   <li>JPA Auditing을 통한 생성/수정 시각 자동 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> Payment Entity -> Database
 *
 * <p>
 * 부작용: 데이터베이스 payments 테이블과 동기화
 */
@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "pg_transaction_id")
    private String pgTransactionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(name = "pg_provider")
    private String pgProvider;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
