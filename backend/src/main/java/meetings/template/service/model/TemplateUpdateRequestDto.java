package meetings.template.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.LogoPosition;

import java.util.List;

/**
 * Service DTO for updating a meeting minutes template.
 * 
 * <p>
 * This DTO is used within the service layer for template update operations.
 * It contains business domain data structures needed to update a template.
 * 
 * <p>
 * All fields are optional to support partial updates.
 * Null values indicate that the field should not be updated.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateUpdateRequestDto {

    private Long categoryId;
    private Boolean clearCategory;
    private String departmentName;
    private String name;
    private String description;
    private String prompt;
    private Long logoFileId;
    private LogoPosition logPosition;
    private String companyHeaderCenterText;
    private DocumentSeparatorStyle documentSeparatorStyle;
    private List<String> emailRecipients;
    private List<String> orders;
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

    public boolean hasUseMeetingOverview() {
        return useMeetingOverview != null;
    }

    public boolean hasUseMeetingContent() {
        return useMeetingContent != null;
    }

    public boolean hasUseRemarks() {
        return useRemarks != null;
    }
}
