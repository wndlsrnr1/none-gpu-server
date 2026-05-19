package meetings.template.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ResourceNotFoundException;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.MinutesTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link TemplateQueryService}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TemplateQueryServiceImpl implements TemplateQueryService {

    private final MinutesTemplateRepository templateRepository;

    @Override
    public MinutesTemplate getTemplateById(Long templateId) {
        return templateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found with id: " + templateId));
    }
}
