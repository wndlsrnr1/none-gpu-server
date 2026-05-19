package meetings.notice.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.repository.NoticeCategoryRepository;
import meetings.notice.service.model.NoticeCategoryCreateRequestDto;
import meetings.notice.service.model.NoticeCategoryDto;
import meetings.notice.service.model.NoticeCategoryUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service implementation for notice category management.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NoticeCategoryServiceImpl implements NoticeCategoryService {

    private static final int DISPLAY_ORDER_STEP = 10;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "code", "label", "displayOrder", "isActive", "createdAt", "updatedAt");

    private final NoticeCategoryRepository noticeCategoryRepository;

    @Override
    @Transactional(readOnly = true)
    public List<NoticeCategoryDto> listPublicCategories() {
        return noticeCategoryRepository.findAllByIsActiveTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(NoticeCategoryDto::of)
                .toList();
    }

    @Override
    public NoticeCategoryDto create(NoticeCategoryCreateRequestDto request) {
        String code = normalizeCode(request.getCode());
        String label = normalizeLabel(request.getLabel());

        if (noticeCategoryRepository.existsByCode(code) || noticeCategoryRepository.existsByLabel(label)) {
            throw new ClientException(ErrorCode.NOTICE_CATEGORY_DUPLICATE,
                    "Notice category already exists. code=%s, label=%s".formatted(code, label));
        }

        NoticeCategory category = NoticeCategory.builder()
                .code(code)
                .label(label)
                .displayOrder(resolveCreateDisplayOrder(request.getDisplayOrder()))
                .isActive(request.getIsActive())
                .build();
        return NoticeCategoryDto.of(noticeCategoryRepository.save(category));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NoticeCategoryDto> list(String keyword, Boolean isActive, Pageable pageable) {
        validateSortFields(pageable);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return noticeCategoryRepository.findAllByFilters(normalizedKeyword, isActive, pageable)
                .map(NoticeCategoryDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeCategoryDto get(Long categoryId) {
        return NoticeCategoryDto.of(findCategory(categoryId));
    }

    @Override
    public NoticeCategoryDto update(Long categoryId, NoticeCategoryUpdateRequestDto request) {
        NoticeCategory category = findCategory(categoryId);
        String label = normalizeLabel(request.getLabel());

        if (noticeCategoryRepository.existsByLabelAndIdNot(label, categoryId)) {
            throw new ClientException(ErrorCode.NOTICE_CATEGORY_DUPLICATE,
                    "Notice category label already exists. label=%s, categoryId=%s".formatted(label, categoryId));
        }

        Integer displayOrder = request.getDisplayOrder() != null
                ? request.getDisplayOrder()
                : category.getDisplayOrder();
        category.update(label, displayOrder, request.getIsActive());
        return NoticeCategoryDto.of(category);
    }

    @Override
    public List<NoticeCategoryDto> reorder(List<Long> categoryIds) {
        validateReorderRequest(categoryIds);
        List<NoticeCategory> categories = noticeCategoryRepository.findAllById(categoryIds);
        Map<Long, NoticeCategory> categoryById = categories.stream()
                .collect(Collectors.toMap(NoticeCategory::getId, Function.identity()));

        if (categoryById.size() != categoryIds.size()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Notice category display order contains unknown category ids.");
        }

        for (int index = 0; index < categoryIds.size(); index++) {
            Long categoryId = categoryIds.get(index);
            NoticeCategory category = categoryById.get(categoryId);
            category.changeDisplayOrder((index + 1) * DISPLAY_ORDER_STEP);
        }

        return categoryIds.stream()
                .map(categoryById::get)
                .map(NoticeCategoryDto::of)
                .toList();
    }

    @Override
    public void delete(Long categoryId) {
        NoticeCategory category = findCategory(categoryId);
        category.deactivate();
    }

    private NoticeCategory findCategory(Long categoryId) {
        return noticeCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOTICE_CATEGORY_NOT_FOUND,
                        "Notice category not found. categoryId=%s".formatted(categoryId)));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeLabel(String label) {
        return label.trim();
    }

    private Integer resolveCreateDisplayOrder(Integer requestedDisplayOrder) {
        if (requestedDisplayOrder != null) {
            return requestedDisplayOrder;
        }

        return noticeCategoryRepository.findTopByOrderByDisplayOrderDesc()
                .map(NoticeCategory::getDisplayOrder)
                .map(displayOrder -> displayOrder + DISPLAY_ORDER_STEP)
                .orElse(DISPLAY_ORDER_STEP);
    }

    private void validateReorderRequest(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Notice category display order must contain at least one category id.");
        }

        if (new LinkedHashSet<>(categoryIds).size() != categoryIds.size()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Notice category display order contains duplicate category ids.");
        }
    }

    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return;
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(field, ALLOWED_SORT_FIELDS));
            }
        });
    }
}
