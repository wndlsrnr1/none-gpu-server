package meetings.stt.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import meetings.session.entity.Session;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 세션 단위 STT 결과를 저장하는 엔티티이다.
 *
 * <p>
 * 호출자/맥락: `SttServiceImpl.saveSessionSttResult`가 세션 음성 변환 결과를 저장할 때 사용한다.
 * `Session`과 1:1로 연결되며, 세그먼트/화자 하위 엔티티를 포함해 전체 STT 결과를 표현한다.
 *
 * <p>
 * 데이터 흐름: STT Result DTO -> SessionStt(+SttSegment/+SttSpeaker) -> DB
 *
 * <p>
 * 부작용: 하위 컬렉션은 `orphanRemoval=true`로 교체 시 기존 행이 삭제된다.
 *
 * <p>
 * 아주 친절한 설명: 같은 세션을 다시 변환하면 이전 세그먼트/화자 데이터가 정리되고 새 값으로 교체된다.
 * 이 구조 덕분에 조회 시 항상 "해당 세션의 최신 STT 결과"만 남는다.
 */
@Entity
@Table(name = "session_stts", indexes = {
        @Index(name = "idx_session_stt_session", columnList = "session_id")
})
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SessionStt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Session that this STT data belongs to.
     * 
     * <p>
     * This field is required and cannot be null.
     * One-to-one relationship with Session.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, unique = true)
    private Session session;

    /**
     * Complete transcribed text from the audio.
     * 
     * <p>
     * This field stores the full transcription text.
     * The content can be very long, so it uses TEXT column type.
     */
    @Column(name = "full_text", nullable = true, columnDefinition = "LONGTEXT")
    private String fullText;

    /**
     * Detected language code.
     * 
     * <p>
     * This field stores the language code detected during STT conversion.
     * Example: "ko", "en", "ja"
     */
    @Column(nullable = true, length = 10)
    private String language;

    /**
     * Audio duration in seconds.
     * 
     * <p>
     * This field stores the duration of the audio file in seconds.
     */
    @Column(nullable = true)
    private Double duration;

    /**
     * Time when the STT data was created.
     * 
     * <p>
     * Automatically set by JPA Auditing when the entity is first saved.
     * This timestamp cannot be updated after creation.
     */
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Time when the STT data was last updated.
     * 
     * <p>
     * Automatically updated by JPA Auditing when the entity is modified.
     */
    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Transcription segments for this STT data.
     * 
     * <p>
     * One-to-many relationship with SttSegment.
     * When SessionStt is deleted, its segments are also deleted (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToMany(mappedBy = "sessionStt", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SttSegment> segments = new ArrayList<>();

    /**
     * Speaker information for this STT data.
     * 
     * <p>
     * One-to-many relationship with SttSpeaker.
     * When SessionStt is deleted, its speakers are also deleted (cascade).
     * This relationship is lazy-loaded for performance.
     */
    @OneToMany(mappedBy = "sessionStt", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SttSpeaker> speakers = new ArrayList<>();

    @Builder
    public SessionStt(Session session, String fullText, String language, Double duration) {
        this.session = session;
        this.fullText = fullText;
        this.language = language;
        this.duration = duration;
    }

    /**
     * SessionStt 식별자를 설정한다.
     *
     * <p>
     * 사용 시점/목적: 주로 테스트 코드에서 엔티티 식별자를 강제로 지정할 때 사용한다.
     * 운영 환경에서는 DB 자동 증가 전략이 값을 채운다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 일반 비즈니스 로직에서는 이 setter를 직접 사용할 일이 거의 없다.
     * 테스트 데이터 구성 시에만 제한적으로 사용하는 것이 안전하다.
     *
     * @param id 설정할 STT 엔티티 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * STT 결과가 속한 세션을 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 세션 연결은 STT 결과 소유권 판단의 기준이 된다.
     *
     * @param session 연결할 세션 엔티티
     */
    public void setSession(Session session) {
        this.session = session;
    }

    /**
     * 전체 전사 텍스트를 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 이 값은 회의록 생성 프롬프트의 핵심 입력으로 사용될 수 있다.
     *
     * @param fullText 저장할 전체 전사 텍스트 (null 허용)
     */
    public void setFullText(String fullText) {
        this.fullText = fullText;
    }

    /**
     * 감지된 언어 코드를 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 언어 코드는 후속 처리(예: 템플릿/모델 선택) 힌트로 활용될 수 있다.
     *
     * @param language 언어 코드(예: ko, en)
     */
    public void setLanguage(String language) {
        this.language = language;
    }

    /**
     * 오디오 길이(초)를 설정한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: duration은 처리량 통계나 과금 계산 근거로도 사용할 수 있다.
     *
     * @param duration 오디오 길이(초)
     */
    public void setDuration(Double duration) {
        this.duration = duration;
    }

    /**
     * 생성 시각을 설정한다.
     *
     * <p>
     * 사용 시점/목적: 테스트에서 시간 기반 검증을 위해 주로 사용한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 운영에서는 감사(Auditing) 기능이 자동으로 값을 채운다.
     *
     * @param createdAt 생성 시각
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 수정 시각을 설정한다.
     *
     * <p>
     * 사용 시점/목적: 테스트에서 갱신 시점 검증을 위해 주로 사용한다.
     *
     * <p>
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 운영에서는 수동 설정보다 JPA Auditing 자동 갱신을 신뢰해야 한다.
     *
     * @param updatedAt 수정 시각
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * STT 세그먼트 컬렉션을 교체한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.saveSessionSttResult`가 변환 결과를 저장할 때 호출한다.
     *
     * <p>
     * 데이터 흐름: 입력 세그먼트 리스트 -> 기존 컬렉션 clear -> 부모(this) 재바인딩 -> 새 컬렉션 저장
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 기존 리스트를 통째로 바꾸지 않고 내부 리스트를 비우고 다시 채운다.
     * 이렇게 해야 JPA orphanRemoval이 정확히 동작해 이전 행이 정상 삭제된다.
     * null 입력이면 빈 컬렉션 상태로 유지된다.
     *
     * @param segments 새로 설정할 세그먼트 리스트 (null 허용)
     */
    public void setSegments(List<SttSegment> segments) {
        if (this.segments == null) {
            this.segments = new ArrayList<>();
        } else {
            this.segments.clear();
        }

        if (segments == null) {
            return;
        }

        for (SttSegment segment : segments) {
            segment.setSessionStt(this);
            this.segments.add(segment);
        }
    }

    /**
     * STT 화자 컬렉션을 교체한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.saveSessionSttResult`에서 화자 통계 정보를 저장할 때 사용한다.
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 세그먼트와 동일하게 기존 컬렉션을 clear 후 재주입한다.
     * 각 화자 엔티티의 부모 참조를 현재 `SessionStt`로 다시 연결해야 연관관계가 깨지지 않는다.
     *
     * @param speakers 새로 설정할 화자 리스트 (null 허용)
     */
    public void setSpeakers(List<SttSpeaker> speakers) {
        if (this.speakers == null) {
            this.speakers = new ArrayList<>();
        } else {
            this.speakers.clear();
        }

        if (speakers == null) {
            return;
        }

        for (SttSpeaker speaker : speakers) {
            speaker.setSessionStt(this);
            this.speakers.add(speaker);
        }
    }
}
