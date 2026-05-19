package meetings.notice.service;

import meetings.notice.service.model.NoticeCategoryCreateRequestDto;
import meetings.notice.service.model.NoticeCategoryDto;
import meetings.notice.service.model.NoticeCategoryUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service contract for notice category use cases.
 */
public interface NoticeCategoryService {

    List<NoticeCategoryDto> listPublicCategories();

    NoticeCategoryDto create(NoticeCategoryCreateRequestDto request);

    Page<NoticeCategoryDto> list(String keyword, Boolean isActive, Pageable pageable);

    NoticeCategoryDto get(Long categoryId);

    NoticeCategoryDto update(Long categoryId, NoticeCategoryUpdateRequestDto request);

    List<NoticeCategoryDto> reorder(List<Long> categoryIds);

    void delete(Long categoryId);
}
