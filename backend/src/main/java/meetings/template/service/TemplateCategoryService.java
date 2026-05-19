package meetings.template.service;

import meetings.template.service.model.TemplateCategoryCreateRequestDto;
import meetings.template.service.model.TemplateCategoryDto;
import meetings.template.service.model.TemplateCategoryUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TemplateCategoryService {

    TemplateCategoryDto create(Long userId, TemplateCategoryCreateRequestDto requestDto);

    TemplateCategoryDto update(Long userId, Long categoryId, TemplateCategoryUpdateRequestDto requestDto);

    Page<TemplateCategoryDto> list(Long userId, Pageable pageable);

    void delete(Long userId, Long categoryId);
}
