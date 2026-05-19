package meetings.notice.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.repository.NoticeCategoryRepository;
import meetings.notice.service.model.NoticeCategoryCreateRequestDto;
import meetings.notice.service.model.NoticeCategoryDto;
import meetings.notice.service.model.NoticeCategoryUpdateRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { NoticeCategoryServiceImpl.class })
@DisplayName("Notice category service tests")
class NoticeCategoryServiceTest {

    @MockBean
    private NoticeCategoryRepository noticeCategoryRepository;

    @Autowired
    private NoticeCategoryService noticeCategoryService;

    @Test
    @DisplayName("listPublicCategories: returns active categories ordered for filter chips")
    void listPublicCategories_ReturnsActiveCategoriesOrderedForFilterChips() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCategory maintenanceCategory = category(2L, "MAINTENANCE", "점검 안내", 20, true);

        when(noticeCategoryRepository.findAllByIsActiveTrueOrderByDisplayOrderAscIdAsc())
                .thenReturn(List.of(updateCategory, maintenanceCategory));

        List<NoticeCategoryDto> result = noticeCategoryService.listPublicCategories();

        assertThat(result).extracting(NoticeCategoryDto::getCode)
                .containsExactly("UPDATE", "MAINTENANCE");
        assertThat(result).extracting(NoticeCategoryDto::getLabel)
                .containsExactly("서비스 업데이트", "점검 안내");
    }

    @Test
    @DisplayName("create: trims values and rejects duplicate code")
    void create_TrimsValuesAndRejectsDuplicateCode() {
        NoticeCategoryCreateRequestDto request = NoticeCategoryCreateRequestDto.builder()
                .code(" update ")
                .label(" 서비스 업데이트 ")
                .displayOrder(10)
                .isActive(true)
                .build();

        when(noticeCategoryRepository.existsByCode("UPDATE")).thenReturn(true);

        assertThatThrownBy(() -> noticeCategoryService.create(request))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOTICE_CATEGORY_DUPLICATE);
        verify(noticeCategoryRepository, never()).save(any(NoticeCategory.class));
    }

    @Test
    @DisplayName("create: saves new category with normalized code and label")
    void create_SavesNewCategoryWithNormalizedCodeAndLabel() {
        NoticeCategoryCreateRequestDto request = NoticeCategoryCreateRequestDto.builder()
                .code(" event ")
                .label(" 이벤트 ")
                .displayOrder(50)
                .isActive(null)
                .build();
        NoticeCategory savedCategory = category(5L, "EVENT", "이벤트", 50, true);

        when(noticeCategoryRepository.existsByCode("EVENT")).thenReturn(false);
        when(noticeCategoryRepository.existsByLabel("이벤트")).thenReturn(false);
        when(noticeCategoryRepository.save(any(NoticeCategory.class))).thenReturn(savedCategory);

        NoticeCategoryDto result = noticeCategoryService.create(request);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getCode()).isEqualTo("EVENT");
        assertThat(result.getLabel()).isEqualTo("이벤트");
        assertThat(result.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("create: assigns next display order when request order is missing")
    void create_AssignsNextDisplayOrderWhenRequestOrderIsMissing() {
        NoticeCategoryCreateRequestDto request = NoticeCategoryCreateRequestDto.builder()
                .code(" release ")
                .label(" 릴리즈 ")
                .displayOrder(null)
                .isActive(true)
                .build();
        NoticeCategory lastCategory = category(4L, "POLICY", "정책 공지", 40, true);
        ArgumentCaptor<NoticeCategory> categoryCaptor = ArgumentCaptor.forClass(NoticeCategory.class);

        when(noticeCategoryRepository.existsByCode("RELEASE")).thenReturn(false);
        when(noticeCategoryRepository.existsByLabel("릴리즈")).thenReturn(false);
        when(noticeCategoryRepository.findTopByOrderByDisplayOrderDesc()).thenReturn(Optional.of(lastCategory));
        when(noticeCategoryRepository.save(any(NoticeCategory.class))).thenAnswer(invocation -> {
            NoticeCategory savedCategory = invocation.getArgument(0, NoticeCategory.class);
            ReflectionTestUtils.setField(savedCategory, "id", 5L);
            return savedCategory;
        });

        NoticeCategoryDto result = noticeCategoryService.create(request);

        verify(noticeCategoryRepository).save(categoryCaptor.capture());
        assertThat(categoryCaptor.getValue().getDisplayOrder()).isEqualTo(50);
        assertThat(result.getDisplayOrder()).isEqualTo(50);
    }

    @Test
    @DisplayName("update: changes label, order, and active state while keeping code")
    void update_ChangesMutableFieldsWhileKeepingCode() {
        NoticeCategory category = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCategoryUpdateRequestDto request = NoticeCategoryUpdateRequestDto.builder()
                .label("제품 업데이트")
                .displayOrder(15)
                .isActive(false)
                .build();

        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(noticeCategoryRepository.existsByLabelAndIdNot("제품 업데이트", 1L)).thenReturn(false);

        NoticeCategoryDto result = noticeCategoryService.update(1L, request);

        assertThat(result.getCode()).isEqualTo("UPDATE");
        assertThat(result.getLabel()).isEqualTo("제품 업데이트");
        assertThat(result.getDisplayOrder()).isEqualTo(15);
        assertThat(result.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("update: keeps current display order when request order is missing")
    void update_KeepsCurrentDisplayOrderWhenRequestOrderIsMissing() {
        NoticeCategory category = category(1L, "UPDATE", "서비스 업데이트", 10, true);
        NoticeCategoryUpdateRequestDto request = NoticeCategoryUpdateRequestDto.builder()
                .label("제품 업데이트")
                .displayOrder(null)
                .isActive(false)
                .build();

        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(noticeCategoryRepository.existsByLabelAndIdNot("제품 업데이트", 1L)).thenReturn(false);

        NoticeCategoryDto result = noticeCategoryService.update(1L, request);

        assertThat(result.getLabel()).isEqualTo("제품 업데이트");
        assertThat(result.getDisplayOrder()).isEqualTo(10);
        assertThat(result.getIsActive()).isFalse();
    }

    @Test
    @DisplayName("reorder: updates categories to requested display order")
    void reorder_UpdatesCategoriesToRequestedDisplayOrder() {
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 30, true);
        NoticeCategory guideCategory = category(3L, "GUIDE", "사용 안내", 10, true);
        NoticeCategory policyCategory = category(4L, "POLICY", "정책 공지", 20, true);

        when(noticeCategoryRepository.findAllById(List.of(3L, 1L, 4L)))
                .thenReturn(List.of(updateCategory, guideCategory, policyCategory));

        List<NoticeCategoryDto> result = noticeCategoryService.reorder(List.of(3L, 1L, 4L));

        assertThat(result).extracting(NoticeCategoryDto::getId)
                .containsExactly(3L, 1L, 4L);
        assertThat(result).extracting(NoticeCategoryDto::getDisplayOrder)
                .containsExactly(10, 20, 30);
    }

    @Test
    @DisplayName("reorder: rejects duplicate category ids")
    void reorder_RejectsDuplicateCategoryIds() {
        assertThatThrownBy(() -> noticeCategoryService.reorder(List.of(1L, 1L)))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("reorder: rejects empty category ids")
    void reorder_RejectsEmptyCategoryIds() {
        assertThatThrownBy(() -> noticeCategoryService.reorder(List.of()))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("reorder: rejects missing category ids")
    void reorder_RejectsMissingCategoryIds() {
        when(noticeCategoryRepository.findAllById(List.of(1L, 999L)))
                .thenReturn(List.of(category(1L, "UPDATE", "서비스 업데이트", 10, true)));

        assertThatThrownBy(() -> noticeCategoryService.reorder(List.of(1L, 999L)))
                .isInstanceOf(ClientException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BAD_REQUEST);
    }

    @Test
    @DisplayName("list: delegates filters and validates sort allowlist")
    void list_DelegatesFiltersAndValidatesSortAllowlist() {
        PageRequest pageable = PageRequest.of(0, 20);
        NoticeCategory updateCategory = category(1L, "UPDATE", "서비스 업데이트", 10, true);

        when(noticeCategoryRepository.findAllByFilters("업데이트", true, pageable))
                .thenReturn(new PageImpl<>(List.of(updateCategory), pageable, 1));

        Page<NoticeCategoryDto> result = noticeCategoryService.list("업데이트", true, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1L);
        assertThat(result.getContent()).extracting(NoticeCategoryDto::getCode)
                .containsExactly("UPDATE");
    }

    @Test
    @DisplayName("delete: deactivates category instead of hard deleting")
    void delete_DeactivatesCategoryInsteadOfHardDeleting() {
        NoticeCategory category = category(1L, "UPDATE", "서비스 업데이트", 10, true);

        when(noticeCategoryRepository.findById(1L)).thenReturn(Optional.of(category));

        noticeCategoryService.delete(1L);

        assertThat(category.getIsActive()).isFalse();
        verify(noticeCategoryRepository, never()).delete(any(NoticeCategory.class));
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
