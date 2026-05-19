package meetings.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.EntityListeners;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 이메일 인증 정보를 관리하는 엔티티.
 *
 * <p>
 * 맥락: 사용자 회원가입 시 이메일 소유권 확인을 위한 인증 코드 발송 및 검증 정보를 저장한다.
 * {@link meetings.accounts.service.RegistrationServiceImpl}에서 인증 정보를 생성하고 관리한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>인증 대상 이메일 및 발송된 6자리 코드 저장</li>
 *   <li>인증 목적(기본값: signup) 및 만료 시간 관리</li>
 *   <li>인증 완료 여부(isUsed) 및 완료 시각 저장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: RegistrationService -> 엔티티 생성 -> DB 저장 -> 인증 코드 검증 시 상태 변경
 *
 * <p>
 * 부작용: markAsUsed() 호출 시 DB의 isUsed 및 verifiedAt 필드가 갱신된다.
 *
 * Email verification entity.
 * 
 * <p>
 * This entity stores email verification code sending and verification
 * information.
 * Used for email verification during user registration.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>email: Email address to verify</li>
 * <li>code: 6-digit verification code</li>
 * <li>purpose: Verification purpose (default: "signup")</li>
 * <li>isUsed: Whether the code has been used</li>
 * <li>verifiedAt: Verification completion time</li>
 * <li>expiresAt: Expiration time (10 minutes after sending)</li>
 * </ul>
 */
@Entity
@Table(name = "email_verifications", indexes = {
        @Index(name = "idx_email_verifications_email_purpose_is_used", columnList = "email, purpose, isUsed")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class EmailVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 20)
    private String purpose = "signup";

    @Column(nullable = false)
    private Boolean isUsed = false;

    @Column
    private LocalDateTime verifiedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 인증 정보 생성을 위한 빌더 생성자.
     *
     * @param email 인증 대상 이메일
     * @param code 발송된 인증 코드
     * @param purpose 인증 목적 (null일 경우 "signup")
     * @param expiresAt 만료 시각
     */
    @Builder
    public EmailVerification(String email, String code, String purpose, LocalDateTime expiresAt) {
        this.email = email;
        this.code = code;
        this.purpose = purpose != null ? purpose : "signup";
        this.expiresAt = expiresAt;
        this.isUsed = false;
    }

    /**
     * 인증 코드를 사용 완료 상태로 표시한다.
     *
     * <p>
     * 맥락: 사용자가 올바른 인증 코드를 입력했을 때 호출된다.
     *
     * <p>
     * 부작용: isUsed를 true로 설정하고 verifiedAt에 현재 시각을 기록한다.
     *
     * Marks the verification code as used.
     * 
     * <p>
     * This method is called when the verification code is validated.
     * Sets isUsed to true and stores the current time in verifiedAt.
     */
    public void markAsUsed() {
        this.isUsed = true;
        this.verifiedAt = LocalDateTime.now();
    }
}
