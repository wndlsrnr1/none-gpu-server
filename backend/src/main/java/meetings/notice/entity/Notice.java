package meetings.notice.entity;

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
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Notice entity stored for the notice center.
 */
@Entity
@Table(name = "notices")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 120)
    private String publicId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private NoticeCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NoticeAudience audience;

    @Column(name = "is_pinned", nullable = false)
    private Boolean isPinned;

    @Column(name = "is_new", nullable = false)
    private Boolean isNew;

    @Column(name = "published_at", nullable = false)
    private LocalDateTime publishedAt;

    @Column(name = "created_by_id")
    private Long createdById;

    @Column(name = "updated_by_id")
    private Long updatedById;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Notice(
            String publicId,
            String title,
            String summary,
            String content,
            NoticeCategory category,
            NoticeAudience audience,
            Boolean isPinned,
            Boolean isNew,
            LocalDateTime publishedAt,
            Long createdById,
            Long updatedById) {
        this.publicId = publicId;
        this.title = title;
        this.summary = summary;
        this.content = content;
        this.category = category;
        this.audience = audience;
        this.isPinned = isPinned != null ? isPinned : false;
        this.isNew = isNew != null ? isNew : false;
        this.publishedAt = publishedAt;
        this.createdById = createdById;
        this.updatedById = updatedById;
    }

    public void update(
            String title,
            String summary,
            String content,
            NoticeCategory category,
            NoticeAudience audience,
            Boolean isPinned,
            Boolean isNew,
            LocalDateTime publishedAt,
            Long updatedById) {
        this.title = title;
        this.summary = summary;
        this.content = content;
        this.category = category;
        this.audience = audience;
        this.isPinned = isPinned;
        this.isNew = isNew;
        this.publishedAt = publishedAt;
        this.updatedById = updatedById;
    }
}
