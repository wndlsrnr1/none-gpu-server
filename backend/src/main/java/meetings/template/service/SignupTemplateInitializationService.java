package meetings.template.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.repository.CompanyRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.DefaultTemplate;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SignupTemplateInitializationService {

    private static final String DEFAULT_TEMPLATE_NAME = "기본 템플릿";
    private static final String DEFAULT_TEMPLATE_DESCRIPTION = "양식에 대한 설명을 입력하세요";
    private static final List<String> DEFAULT_SECTION_ORDERS = List.of(
            "참석자", "주요요약", "결정사항", "향후일정", "회의내용", "비고");

    private final CompanyRepository companyRepository;
    private final MinutesTemplateRepository templateRepository;
    private final DefaultTemplateRepository defaultTemplateRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void initializeForCompany(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Company not found while initializing signup template. companyId=%s".formatted(companyId)));

        MinutesTemplate template = templateRepository.findFirstByCompanyIdAndName(companyId, DEFAULT_TEMPLATE_NAME)
                .orElseGet(() -> templateRepository.save(MinutesTemplate.builder()
                        .company(company)
                        .department(null)
                        .name(DEFAULT_TEMPLATE_NAME)
                        .description(DEFAULT_TEMPLATE_DESCRIPTION)
                        .prompt(MinutesTemplate.defaultPrompt())
                        .logPosition(LogoPosition.TOP_LEFT)
                        .orders(DEFAULT_SECTION_ORDERS)
                        .useMeetingOverview(true)
                        .useMeetingContent(true)
                        .useAuthor(true)
                        .useParticipants(true)
                        .useTitle(true)
                        .useSummary(true)
                        .useDecisions(true)
                        .useFutureSchedule(true)
                        .useRemarks(true)
                        .useMeetingDate(true)
                        .build()));

        Optional<DefaultTemplate> existingDefault = defaultTemplateRepository.findByCompanyId(companyId);
        if (existingDefault.isPresent()) {
            DefaultTemplate defaultTemplate = existingDefault.get();
            defaultTemplate.setDepartment(null);
            defaultTemplate.setTemplate(template);
            defaultTemplateRepository.save(defaultTemplate);
            return;
        }

        DefaultTemplate newDefaultTemplate = DefaultTemplate.builder()
                .company(company)
                .department(null)
                .template(template)
                .build();
        defaultTemplateRepository.save(newDefaultTemplate);
    }
}
