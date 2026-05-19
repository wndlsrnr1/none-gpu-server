package meetings.notice.repository;

import meetings.config.QueryDslConfig;
import meetings.config.JpaConfig;
import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.repository.NoticeCategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({JpaConfig.class, QueryDslConfig.class})
@DisplayName("Notice repository filtering tests")
class NoticeRepositoryTest {

    @Autowired
    private NoticeRepository noticeRepository;

    @Autowired
    private NoticeCategoryRepository noticeCategoryRepository;

    @Test
    @DisplayName("findAllForPublic: filters audience/category/keyword and orders pinned notices first")
    void findAllForPublic_FiltersAndOrdersPinnedFirst() {
        LocalDateTime now = LocalDateTime.of(2026, 3, 31, 9, 0);
        NoticeCategory updateCategory = noticeCategoryRepository.save(category("UPDATE", "서비스 업데이트", 10, true));
        NoticeCategory maintenanceCategory = noticeCategoryRepository.save(category("MAINTENANCE", "점검 안내", 20, true));
        Notice pinnedUpdate = noticeRepository.save(Notice.builder()
                .publicId("notice-template-refresh")
                .title("회의록 양식 추천 흐름이 더 빨라졌습니다")
                .summary("템플릿 선택 화면 응답성을 다듬었습니다.")
                .content("회의록 본문")
                .category(updateCategory)
                .audience(NoticeAudience.ALL)
                .isPinned(true)
                .isNew(true)
                .publishedAt(now.minusDays(2))
                .build());
        noticeRepository.save(Notice.builder()
                .publicId("notice-admin-only")
                .title("관리자 회의록 공지")
                .summary("관리자 전용입니다.")
                .content("회의록 관리자 본문")
                .category(updateCategory)
                .audience(NoticeAudience.ADMIN)
                .isPinned(true)
                .isNew(false)
                .publishedAt(now)
                .build());
        Notice recentUpdate = noticeRepository.save(Notice.builder()
                .publicId("notice-mobile-records")
                .title("모바일 회의록 화면 업데이트")
                .summary("최근 회의록 화면을 다듬었습니다.")
                .content("모바일 본문")
                .category(updateCategory)
                .audience(NoticeAudience.USER)
                .isPinned(false)
                .isNew(false)
                .publishedAt(now.minusDays(1))
                .build());
        noticeRepository.save(Notice.builder()
                .publicId("notice-maintenance")
                .title("정기 점검")
                .summary("점검 안내입니다.")
                .content("점검 본문")
                .category(maintenanceCategory)
                .audience(NoticeAudience.ALL)
                .isPinned(false)
                .isNew(false)
                .publishedAt(now.plusDays(1))
                .build());

        Page<Notice> result = noticeRepository.findAllForPublic(
                "UPDATE",
                "회의록",
                Set.of(NoticeAudience.ALL, NoticeAudience.USER),
                PageRequest.of(0, 20));

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).extracting(Notice::getPublicId)
                .containsExactly(pinnedUpdate.getPublicId(), recentUpdate.getPublicId());
    }

    @Test
    @DisplayName("findAllForAdmin: filters pinned notices by audience and keyword")
    void findAllForAdmin_FiltersPinnedByAudienceAndKeyword() {
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0);
        NoticeCategory policyCategory = noticeCategoryRepository.save(category("POLICY", "정책 공지", 40, true));
        Notice adminNotice = noticeRepository.save(Notice.builder()
                .publicId("notice-admin-policy")
                .title("관리자 정책 공지")
                .summary("관리자 정책입니다.")
                .content("정책 본문")
                .category(policyCategory)
                .audience(NoticeAudience.ADMIN)
                .isPinned(true)
                .isNew(false)
                .publishedAt(now)
                .build());
        noticeRepository.save(Notice.builder()
                .publicId("notice-user-policy")
                .title("사용자 정책 공지")
                .summary("사용자 정책입니다.")
                .content("정책 본문")
                .category(policyCategory)
                .audience(NoticeAudience.USER)
                .isPinned(true)
                .isNew(false)
                .publishedAt(now)
                .build());

        Page<Notice> result = noticeRepository.findAllForAdmin(
                "POLICY",
                NoticeAudience.ADMIN,
                "정책",
                true,
                PageRequest.of(0, 20));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(Notice::getPublicId)
                .containsExactly(adminNotice.getPublicId());
    }

    private NoticeCategory category(String code, String label, Integer displayOrder, Boolean isActive) {
        return NoticeCategory.builder()
                .code(code)
                .label(label)
                .displayOrder(displayOrder)
                .isActive(isActive)
                .build();
    }
}
