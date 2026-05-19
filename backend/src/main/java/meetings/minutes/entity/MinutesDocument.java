package meetings.minutes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.storage.entity.File;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 세션 단위로 생성된 회의록 문서 메타데이터를 보관하는 엔티티다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl}가 문서 생성 완료 후 파일 참조를 영속화할 때 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>{@code sessionId + format} 유일성 계약을 엔티티 레벨에서 표현한다.</li>
 *   <li>생성 기준이 된 {@code minutesId}와 실제 저장된 {@code file} 참조를 함께 관리한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 문서 생성 서비스 -> MinutesDocument 생성/갱신 -> {@code minutes_documents} 테이블 저장
 *
 * <p>부작용: 저장 시 DB 레코드가 생성되거나 기존 레코드의 참조가 갱신된다.
 *
 * <p>반환값: 엔티티 자체이며 반환값 없음
 *
 * <p>아주 친절한 설명: 이 엔티티는 "어떤 세션에서 어떤 형식의 문서가 마지막으로 생성되었는가"를
 * 추적하기 위한 표다. 파일 자체 바이트는 storage 도메인에 있고, 여기에는 파일 ID 참조만 남는다.
 * 같은 세션에서 같은 포맷(PDF/DOCX/HWP)을 다시 만들면 새 레코드를 늘리는 대신 이 엔티티를 갱신한다.
 */
@Entity
@Table(
        name = "minutes_documents",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_minutes_documents_session_format", columnNames = {"session_id", "format"})
        },
        indexes = {
                @Index(name = "idx_minutes_documents_session", columnList = "session_id"),
                @Index(name = "idx_minutes_documents_minutes", columnList = "minutes_id"),
                @Index(name = "idx_minutes_documents_file", columnList = "file_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MinutesDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "minutes_id", nullable = false)
    private Long minutesId;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 16)
    private MinutesDocumentFormat format;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    private File file;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 문서 메타데이터 엔티티를 생성한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스의 신규 저장 분기에서만 사용한다.
     *
     * <p>데이터 흐름: 서비스 계층 입력값 -> 엔티티 필드 바인딩 -> JPA 저장 대기 상태
     *
     * <p>부작용: 없음 (엔티티 필드 초기화만 수행)
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: 생성 시점에는 파일 내용이 아니라 파일 엔티티 참조만 연결한다.
     * 이후 동일 세션/포맷 재생성 시에는 새 객체 대신 {@link #updateReference(Long, File)}로 교체한다.
     *
     * @param sessionId 문서가 속한 세션 ID (null 불가)
     * @param minutesId 문서 생성 기준이 된 회의록 ID (null 불가)
     * @param format 생성 포맷(PDF/DOCX/HWP) (null 불가)
     * @param file storage 도메인 파일 엔티티 참조 (null 불가)
     */
    @Builder
    public MinutesDocument(Long sessionId, Long minutesId, MinutesDocumentFormat format, File file) {
        this.sessionId = sessionId;
        this.minutesId = minutesId;
        this.format = format;
        this.file = file;
    }

    /**
     * 동일 세션/포맷 문서의 최신 회의록 참조와 파일 참조를 갱신한다.
     *
     * <p>호출자/맥락: 문서 재생성 시 덮어쓰기 저장 분기에서 호출된다.
     *
     * <p>데이터 흐름: 재생성 결과(minutesId, file) -> 엔티티 상태 변경 -> save 시 UPDATE 반영
     *
     * <p>부작용: 엔티티 변경 감지로 인해 DB UPDATE가 발생할 수 있다.
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: 이 메서드는 "같은 문서 슬롯을 최신 결과로 갈아끼운다"는 의미다.
     * 세션+포맷 유일성 때문에 레코드를 새로 만들지 않고 참조만 업데이트하는 것이 핵심이다.
     *
     * @param minutesId 최신 생성 기준 회의록 ID (null 불가)
     * @param file 최신 생성 결과 파일 엔티티 (null 불가)
     */
    public void updateReference(Long minutesId, File file) {
        this.minutesId = minutesId;
        this.file = file;
    }
}
