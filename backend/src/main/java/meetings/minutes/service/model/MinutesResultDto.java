package meetings.minutes.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Getter;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.Minutes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 회의록 상세 정보를 전달하는 서비스 DTO.
 * 
 * <p>
 * 맥락: 서비스 계층에서 회의록 정보를 조회하여 컨트롤러로 반환할 때 사용된다.
 * 엔티티와 API 응답 레이어 간의 결합도를 낮추기 위해 사용된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>회의록 기본 정보(제목, 요약, 본문, 일시 등) 보관</li>
 *   <li>참석자, 결정 사항, 일정 목록 등 구조화된 데이터 포함</li>
 *   <li>템플릿 기반의 동적 커스텀 필드를 Map 형태로 변환하여 제공</li>
 *   <li>부서명, 작성자, 로고 위치 등 메타데이터 포함</li>
 * </ul>
 */
@Getter
@Builder
public class MinutesResultDto {

    private final Long id;
    private final Long sessionId;
    private final Long createdById;
    private final String title;
    private final String summary;
    private final String fullContent;
    private final String templateName;
    private final LocalDateTime meetingAt;
    private final Long durationSec;
    private final List<String> participants;
    private final List<ScheduleDto> schedules;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final Long documentSizeBytes;

    // New fields
    private final String departmentName;
    private final String logPosition;
    private final String companyHeaderCenterText;
    private final DocumentSeparatorStyle documentSeparatorStyle;
    private final String author;
    private final String meetingOverview;
    private final String meetingContent;
    private final String remarks;
    private final List<String> sectionOrders;
    private final List<String> decisions;
    private final List<String> emailRecipients;

    /** Logo file URL from template */
    private String logoFileUrl;

    public void setLogoFileUrl(String logoFileUrl) {
        this.logoFileUrl = logoFileUrl;
    }

    /** Custom fields from template (e.g., "하이", "인사이트") */
    private final Map<String, Object> customFields;

    /**
     * Creates a MinutesResultDto from Minutes entity.
     *
     * @param entity Minutes entity
     * @return MinutesResultDto
     */
    public static MinutesResultDto of(Minutes entity) {
        return of(entity, 0L);
    }

    /**
     * Creates a MinutesResultDto from Minutes entity and list-only document cache size.
     *
     * @param entity Minutes entity
     * @param documentSizeBytes generated document cache size in bytes
     * @return MinutesResultDto
     */
    public static MinutesResultDto of(Minutes entity, Long documentSizeBytes) {
        return MinutesResultDto.builder()
                .id(entity.getId())
                .sessionId(entity.getSession().getId())
                .createdById(entity.getCreatedBy().getId())
                .title(entity.getTitle())
                .summary(entity.getSummary())
                .fullContent(entity.getFullContent())
                .templateName(entity.getTemplateName())
                .meetingAt(entity.getMeetingAt())
                .durationSec(entity.getSession() != null && entity.getSession().getRecording() != null
                        ? entity.getSession().getRecording().getDurationSec()
                        : null)
                .participants(entity.getParticipantsJson())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .documentSizeBytes(documentSizeBytes == null ? 0L : documentSizeBytes)
                .schedules(entity.getSchedules() != null ? entity.getSchedules().stream().map(ScheduleDto::of).toList()
                        : List.of())
                // New fields
                .departmentName(entity.getDepartmentName())
                .logPosition(entity.getLogPosition())
                .companyHeaderCenterText(entity.getCompanyHeaderCenterText())
                .documentSeparatorStyle(entity.getDocumentSeparatorStyle())
                .author(entity.getAuthor())
                .meetingOverview(entity.getMeetingOverview())
                .meetingContent(entity.getMeetingContent())
                .remarks(entity.getRemarks())
                .sectionOrders(entity.getSectionOrders())
                .decisions(entity.getDecisionsJson())
                .emailRecipients(entity.getEmailRecipientsJson())
                .customFields(convertJsonNodeToMap(entity.getAdditionalFieldsJson()))
                .build();
    }

    /**
     * Converts JsonNode to Map for API response.
     */
    private static Map<String, Object> convertJsonNodeToMap(JsonNode jsonNode) {
        if (jsonNode == null || jsonNode.isNull()) {
            return Map.of();
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.convertValue(jsonNode,
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {
                    });
        } catch (Exception e) {
            return Map.of();
        }
    }
}
