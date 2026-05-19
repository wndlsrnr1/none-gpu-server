package meetings.support.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.User;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 사용자가 등록한 1:1 문의 엔티티.
 *
 * <p>
 * 호출자/맥락: support 서비스 계층이 사용자 문의 생성, 조회, 관리자 답변 등록 시 사용한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>문의 제목, 내용, 답변 상태 저장</li>
 *   <li>문의 작성자와 답변 관리자 연결</li>
 *   <li>답변 등록 시 상태 전이 표현</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller 요청 -> Service 검증 -> SupportInquiry 저장 -> DTO 응답.
 *
 * <p>
 * 부작용: JPA가 support_inquiries 테이블과 동기화한다.
 *
 * <p>
 * 아주 친절한 설명: 1:1 문의 한 건을 데이터베이스에 저장하는 객체다. 사용자가 만들면 PENDING으로 시작한다.
 * 관리자가 답변하면 ANSWERED로 바뀐다.
 */
@Entity
@Table(name = "support_inquiries")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SupportInquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 5000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SupportInquiryStatus status;

    @Column(length = 5000)
    private String answer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answered_by_user_id")
    private User answeredBy;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 답변 대기 상태의 새 문의를 생성한다.
     *
     * <p>
     * 호출자/맥락: 사용자 문의 생성 서비스가 검증과 trim을 끝낸 값으로 호출한다.
     *
     * <p>
     * 부작용: 아직 DB 저장 전 객체만 만든다.
     *
     * <p>
     * 아주 친절한 설명: 새 문의는 항상 답변 대기 상태로 시작한다. 제목과 내용 검증은 서비스가 먼저 끝낸다.
     * 저장 시간은 JPA Auditing이 채운다.
     *
     * @param user 문의 작성자
     * @param title 문의 제목
     * @param content 문의 내용
     * @return 새 문의 엔티티
     */
    public static SupportInquiry create(User user, String title, String content) {
        SupportInquiry inquiry = new SupportInquiry();
        inquiry.user = user;
        inquiry.title = title;
        inquiry.content = content;
        inquiry.status = SupportInquiryStatus.PENDING;
        return inquiry;
    }

    /**
     * 관리자 답변을 등록한다.
     *
     * <p>
     * 호출자/맥락: 관리자 문의 서비스가 답변 요청을 처리할 때 호출한다.
     *
     * <p>
     * 부작용: 문의 상태와 답변 메타데이터가 변경된다.
     *
     * <p>
     * 아주 친절한 설명: 답변이 들어오면 화면의 상태가 답변 완료로 바뀐다. 기존 답변이 있어도 최신 답변으로 덮어쓴다.
     * 빈 답변 검증은 서비스가 담당한다.
     *
     * @param answer 답변 내용
     * @param answeredBy 답변을 등록한 관리자
     * @param answeredAt 답변 등록 시각
     */
    public void answer(String answer, User answeredBy, LocalDateTime answeredAt) {
        this.answer = answer;
        this.answeredBy = answeredBy;
        this.answeredAt = answeredAt;
        this.status = SupportInquiryStatus.ANSWERED;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
