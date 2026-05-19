package meetings.template.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.LogoPosition;
import meetings.template.entity.MinutesTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service DTO for meeting minutes template.
 * 
 * <p>
 * This DTO is used within the service layer for template data transfer.
 * It contains business domain data structures for template information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateDto {

    private Long id;
    private Long companyId;
    private Long categoryId;
    private String categoryName;
    private Long departmentId;
    private String departmentName;
    private String name;
    private String description;
    private String prompt;
    private LogoPosition logPosition;
    private String companyHeaderCenterText;
    private DocumentSeparatorStyle documentSeparatorStyle;
    private List<String> emailRecipients;
    private List<String> orders;
    private Long logoFileId;
    private String logoFileUrl;
    private Boolean useMeetingOverview;
    private Boolean useMeetingContent;
    private Boolean useAuthor;
    private Boolean useParticipants;
    private Boolean useTitle;
    private Boolean useSummary;
    private Boolean useDecisions;
    private Boolean useFutureSchedule;
    private Boolean useRemarks;
    private Boolean useMeetingDate;
    private JsonNode fieldsSchemaJson;
    private JsonNode fieldInstructionsJson;
    private Boolean isDefault;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Creates a TemplateDto from a MinutesTemplate entity.
     * 
     * @param template MinutesTemplate entity (must not be null)
     * @return TemplateDto instance
     */
    public static TemplateDto of(MinutesTemplate template) {
        return TemplateDto.builder()
                .id(template.getId())
                .companyId(template.getCompany().getId())
                .categoryId(template.getCategory() != null ? template.getCategory().getId() : null)
                .categoryName(template.getCategory() != null ? template.getCategory().getName() : null)
                .departmentId(template.getDepartment() != null ? template.getDepartment().getId() : null)
                .departmentName(template.getDepartment() != null ? template.getDepartment().getName() : null)
                .name(template.getName())
                .description(template.getDescription())
                .prompt(template.getPrompt())
                .logPosition(template.getLogPosition())
                .companyHeaderCenterText(template.getCompanyHeaderCenterText())
                .documentSeparatorStyle(template.getDocumentSeparatorStyle())
                .emailRecipients(template.getEmailRecipients())
                .orders(template.getOrders())
                .logoFileId(template.getLogoFile() != null ? template.getLogoFile().getId() : null)
                .logoFileUrl(null) // URL is set in Service layer using FileStorageService
                .useMeetingOverview(template.getUseMeetingOverview())
                .useMeetingContent(template.getUseMeetingContent())
                .useAuthor(template.getUseAuthor())
                .useParticipants(template.getUseParticipants())
                .useTitle(template.getUseTitle())
                .useSummary(template.getUseSummary())
                .useDecisions(template.getUseDecisions())
                .useFutureSchedule(template.getUseFutureSchedule())
                .useRemarks(template.getUseRemarks())
                .useMeetingDate(template.getUseMeetingDate())
                .fieldsSchemaJson(template.getFieldsSchemaJson())
                .fieldInstructionsJson(template.getFieldInstructionsJson())
                .isDefault(false)
                .createdAt(template.getCreatedAt())
                .updatedAt(template.getUpdatedAt())
                .build();
    }
}
