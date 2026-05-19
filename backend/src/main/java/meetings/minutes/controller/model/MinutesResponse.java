package meetings.minutes.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.ScheduleDto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response DTO for Minutes HTTP API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesResponse {

    private Long id;
    private Long sessionId;
    private Long createdById;
    private String title;
    private String summary;
    private String fullContent;
    private String templateName;
    private LocalDateTime meetingAt;
    private Long durationSec;
    private List<String> participants;
    private List<ScheduleDto> schedules;
    private LocalDateTime createdAt;

    // New fields
    private String departmentName;
    private String logPosition;
    private String companyHeaderCenterText;
    private DocumentSeparatorStyle documentSeparatorStyle;
    private String author;
    private String meetingOverview;
    private String meetingContent;
    private String remarks;
    private List<String> sectionOrders;
    private List<String> decisions;
    private List<String> emailRecipients;
    private String logoFileUrl;

    /** Custom fields from template (e.g., "하이", "인사이트") */
    private Map<String, Object> customFields;

    /**
     * Creates from Service DTO.
     *
     * @param dto MinutesResultDto
     * @return MinutesResponse
     */
    public static MinutesResponse of(MinutesResultDto dto) {
        return MinutesResponse.builder()
                .id(dto.getId())
                .sessionId(dto.getSessionId())
                .createdById(dto.getCreatedById())
                .title(dto.getTitle())
                .summary(dto.getSummary())
                .fullContent(dto.getFullContent())
                .templateName(dto.getTemplateName())
                .meetingAt(dto.getMeetingAt())
                .durationSec(dto.getDurationSec())
                .participants(dto.getParticipants())
                .schedules(dto.getSchedules())
                .createdAt(dto.getCreatedAt())
                // New fields
                .departmentName(dto.getDepartmentName())
                .logPosition(dto.getLogPosition())
                .companyHeaderCenterText(dto.getCompanyHeaderCenterText())
                .documentSeparatorStyle(dto.getDocumentSeparatorStyle())
                .author(dto.getAuthor())
                .meetingOverview(dto.getMeetingOverview())
                .meetingContent(dto.getMeetingContent())
                .remarks(dto.getRemarks())
                .sectionOrders(dto.getSectionOrders())
                .decisions(dto.getDecisions())
                .emailRecipients(dto.getEmailRecipients())
                .logoFileUrl(dto.getLogoFileUrl())
                .customFields(dto.getCustomFields())
                .build();
    }
}
