package meetings.notice.service;

import meetings.accounts.entity.UserType;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.repository.NoticeCategoryRepository;
import meetings.notice.repository.NoticeRepository;
import meetings.notice.service.model.NoticeCreateRequestDto;
import meetings.notice.service.model.NoticeDto;
import meetings.notice.service.model.NoticeUpdateRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { NoticeServiceImpl.class })
@DisplayName("Notice service tests")
class NoticeServiceTest {

    @MockBean
    private NoticeRepository noticeRepository;

    @MockBean
    private NoticeCategoryRepository noticeCategoryRepository;

    @Autowired
    private NoticeService noticeService;

    @Test
    @DisplayName("create: creates notice with normalized paragraphs and default publishedAt")
    void create_CreatesNoticeWithNormalizedParagraphsAndDefaultPublishedAt() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCreateRequestDto request = NoticeCreateRequestDto.builder()
                .publicId("notice-template-refresh")
                .title("회의록 양식 추천 흐름이 더 빨라졌습니다")
                .summary("템플릿 선택 화면 응답성을 다듬었습니다.")
                .content(List.of("첫 문단", "", "둘째 문단"))
                .category("UPDATE")
                .categoryId(1L)
                .audience(NoticeAudience.ALL)
                .isPinned(true)
                .isNew(true)
                .publishedAt(null)
                .build();
        Notice savedNotice = Notice.builder()
                .publicId("notice-template-refresh")
                .title("회의록 양식 추천 흐름이 더 빨라졌습니다")
                .summary("템플릿 선택 화면 응답성을 다듬었습니다.")
                .content("첫 문단\n\n둘째 문단")
                .category(updateCategory)
                .audience(NoticeAudience.ALL)
                .isPinned(true)
                .isNew(true)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();

        when(noticeRepository.existsByPublicId("notice-template-refresh")).thenReturn(false);
        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(updateCategory));
        when(noticeRepository.save(any(Notice.class))).thenReturn(savedNotice);

        NoticeDto result = noticeService.create(request, 9L);

        assertThat(result.getId()).isEqualTo("notice-template-refresh");
        assertThat(result.getCategory()).isEqualTo("UPDATE");
        assertThat(result.getCategoryId()).isEqualTo(1L);
        assertThat(result.getCategoryLabel()).isEqualTo("서비스 업데이트");
        assertThat(result.getContent()).containsExactly("첫 문단", "둘째 문단");
        verify(noticeRepository).save(any(Notice.class));
    }

    @Test
    @DisplayName("create: generates publicId when request omits publicId")
    void create_GeneratesPublicIdWhenRequestOmitsPublicId() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCreateRequestDto request = NoticeCreateRequestDto.builder()
                .publicId(null)
                .title("자동 ID 공지")
                .summary("요약")
                .content(List.of("본문"))
                .category("UPDATE")
                .categoryId(1L)
                .audience(NoticeAudience.ALL)
                .isPinned(false)
                .isNew(false)
                .build();
        ArgumentCaptor<Notice> noticeCaptor = ArgumentCaptor.forClass(Notice.class);

        when(noticeRepository.existsByPublicId(anyString())).thenReturn(false);
        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(updateCategory));
        when(noticeRepository.save(any(Notice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NoticeDto result = noticeService.create(request, 9L);

        assertThat(result.getId()).matches("^notice-[0-9a-f]{12}$");
        verify(noticeRepository).save(noticeCaptor.capture());
        assertThat(noticeCaptor.getValue().getPublicId()).isEqualTo(result.getId());
    }

    @Test
    @DisplayName("create: rejects duplicate publicId")
    void create_RejectsDuplicatePublicId() {
        NoticeCreateRequestDto request = NoticeCreateRequestDto.builder()
                .publicId("notice-template-refresh")
                .title("공지")
                .summary("요약")
                .content(List.of("본문"))
                .category("UPDATE")
                .audience(NoticeAudience.ALL)
                .build();

        when(noticeRepository.existsByPublicId("notice-template-refresh")).thenReturn(true);

        assertThatThrownBy(() -> noticeService.create(request, 9L))
                .isInstanceOf(ClientException.class)
                .hasMessageContaining("Notice publicId already exists");
        verify(noticeRepository, never()).save(any(Notice.class));
    }

    @Test
    @DisplayName("create: resolves legacy category code when categoryId is omitted")
    void create_ResolvesLegacyCategoryCodeWhenCategoryIdIsOmitted() {
        NoticeCategory guideCategory = category(3L, "GUIDE", "사용 안내", 30, true);
        NoticeCreateRequestDto request = NoticeCreateRequestDto.builder()
                .publicId("notice-guide")
                .title("가이드 공지")
                .summary("요약")
                .content(List.of("본문"))
                .category(" guide ")
                .audience(NoticeAudience.USER)
                .build();
        Notice savedNotice = Notice.builder()
                .publicId("notice-guide")
                .title("가이드 공지")
                .summary("요약")
                .content("본문")
                .category(guideCategory)
                .audience(NoticeAudience.USER)
                .isPinned(false)
                .isNew(false)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();

        when(noticeRepository.existsByPublicId("notice-guide")).thenReturn(false);
        when(noticeCategoryRepository.findByCode("GUIDE")).thenReturn(Optional.of(guideCategory));
        when(noticeRepository.save(any(Notice.class))).thenReturn(savedNotice);

        NoticeDto result = noticeService.create(request, 9L);

        assertThat(result.getCategory()).isEqualTo("GUIDE");
        assertThat(result.getCategoryId()).isEqualTo(3L);
        assertThat(result.getCategoryLabel()).isEqualTo("사용 안내");
    }

    @Test
    @DisplayName("create: rejects mismatched categoryId and legacy category code")
    void create_RejectsMismatchedCategoryIdAndLegacyCategoryCode() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCreateRequestDto request = NoticeCreateRequestDto.builder()
                .publicId("notice-mismatch")
                .title("공지")
                .summary("요약")
                .content(List.of("본문"))
                .categoryId(1L)
                .category("GUIDE")
                .audience(NoticeAudience.USER)
                .build();

        when(noticeRepository.existsByPublicId("notice-mismatch")).thenReturn(false);
        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(updateCategory));

        assertThatThrownBy(() -> noticeService.create(request, 9L))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BAD_REQUEST);
        verify(noticeRepository, never()).save(any(Notice.class));
    }

    @Test
    @DisplayName("getPublicNotice: hides admin audience from normal users")
    void getPublicNotice_HidesAdminAudienceFromNormalUsers() {
        NoticeCategory policyCategory = category(4L, "POLICY", "정책 공지", 40, true);
        Notice adminNotice = Notice.builder()
                .publicId("notice-admin-only")
                .title("관리자 공지")
                .summary("요약")
                .content("본문")
                .category(policyCategory)
                .audience(NoticeAudience.ADMIN)
                .isPinned(false)
                .isNew(false)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();

        when(noticeRepository.findByPublicId("notice-admin-only")).thenReturn(Optional.of(adminNotice));

        assertThatThrownBy(() -> noticeService.getPublicNotice("notice-admin-only", UserType.USER))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOTICE_NOT_FOUND);
    }

    @Test
    @DisplayName("listPublicNotices: validates sort allowlist")
    void listPublicNotices_ValidatesSortAllowlist() {
        PageRequest invalidPageable = PageRequest.of(0, 20, Sort.by("invalidField"));

        assertThatThrownBy(() -> noticeService.listPublicNotices(
                "UPDATE",
                "회의록",
                UserType.USER,
                invalidPageable))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("bulkDelete: deletes only existing requested publicIds")
    void bulkDelete_DeletesOnlyExistingRequestedPublicIds() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCategory guideCategory = category(3L, "GUIDE", "사용 안내", 30, true);
        Notice firstNotice = Notice.builder()
                .publicId("notice-one")
                .title("공지 1")
                .summary("요약")
                .content("본문")
                .category(updateCategory)
                .audience(NoticeAudience.ALL)
                .isPinned(false)
                .isNew(false)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();
        Notice secondNotice = Notice.builder()
                .publicId("notice-two")
                .title("공지 2")
                .summary("요약")
                .content("본문")
                .category(guideCategory)
                .audience(NoticeAudience.USER)
                .isPinned(false)
                .isNew(false)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();

        when(noticeRepository.findAllByPublicIdIn(List.of("notice-one", "notice-two")))
                .thenReturn(List.of(firstNotice, secondNotice));

        noticeService.bulkDelete(List.of("notice-one", "notice-two"));

        verify(noticeRepository).deleteAll(List.of(firstNotice, secondNotice));
    }

    @Test
    @DisplayName("listAdminNotices: delegates admin filters")
    void listAdminNotices_DelegatesAdminFilters() {
        PageRequest pageable = PageRequest.of(0, 20);
        NoticeCategory policyCategory = category(4L, "POLICY", "정책 공지", 40, true);
        Notice notice = Notice.builder()
                .publicId("notice-admin-policy")
                .title("관리자 정책 공지")
                .summary("요약")
                .content("본문")
                .category(policyCategory)
                .audience(NoticeAudience.ADMIN)
                .isPinned(true)
                .isNew(false)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();
        when(noticeRepository.findAllForAdmin(
                eq("POLICY"),
                eq(NoticeAudience.ADMIN),
                eq("정책"),
                eq(true),
                eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(notice), pageable, 1));

        Page<NoticeDto> result = noticeService.listAdminNotices(
                "POLICY",
                NoticeAudience.ADMIN,
                "정책",
                true,
                pageable);

        assertThat(result.getContent()).extracting(NoticeDto::getId)
                .containsExactly("notice-admin-policy");
    }

    private NoticeCategory category(Long id, String code, String label, Integer displayOrder, Boolean isActive) {
        NoticeCategory category = NoticeCategory.builder()
                .code(code)
                .label(label)
                .displayOrder(displayOrder)
                .isActive(isActive)
                .build();
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }
}
