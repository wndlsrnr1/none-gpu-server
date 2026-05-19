package meetings.minutes.controller.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.service.model.MinutesUpdateRequestDto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Request DTO for updating meeting minutes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesUpdateRequest {

    @Schema(description = "회의록 제목 / Title", example = "프로젝트 주간 회의")
    @Size(max = 500)
    private String title;

    @Schema(description = "요약 / Summary", example = "이번 주 진행 상황 공유 및 다음 주 계획 논의")
    private String summary;

    @Schema(description = "전체 내용 / Full content", example = "참석자 발언 내용 전체...")
    private String fullContent;

    @Schema(description = "템플릿 이름 / Template name", example = "주간 회의 템플릿")
    @Size(max = 255)
    private String templateName;

    @Schema(description = "회의 일시 / Meeting date and time", example = "2023-12-25T10:00:00")
    private LocalDateTime meetingAt;

    @Schema(description = "참석자 목록 / Participants", example = "[\"홍길동\", \"김철수\"]")
    private List<String> participants;

    @Schema(description = "일정 목록 / Schedules")
    @Valid
    private List<ScheduleUpdateRequest> schedules;

    @Schema(description = "부서명 / Department name", example = "개발팀")
    @Size(max = 255)
    private String departmentName;

    @Schema(description = "로고 위치 / Logo position", example = "TOP_LEFT")
    @Size(max = 50)
    private String logPosition;

    @Schema(description = "작성자 / Author", example = "홍길동")
    @Size(max = 255)
    private String author;

    @Schema(description = "문서 중앙 보조 문구 / Center document subtitle", example = "플레이콘 회의 기록 문서")
    @Size(max = 255)
    private String companyHeaderCenterText;

    @Schema(description = "문서 메타 하단 구분선 스타일 / Document separator style", example = "DASH_DOT_DOT")
    private DocumentSeparatorStyle documentSeparatorStyle;

    @Schema(description = "회의 개요 / Meeting overview", example = "프로젝트 진행 상황 점검을 위한 정기 회의")
    private String meetingOverview;

    @Schema(description = "회의 내용 / Meeting content", example = "이번 회의에서는 스프린트 진행 이슈와 다음 액션 아이템을 논의했습니다.")
    private String meetingContent;

    @Schema(description = "비고 / Remarks", example = "다음 회의 전까지 참고 자료를 공유합니다.")
    private String remarks;

    @Schema(description = "섹션 순서 / Section orders", example = "[\"meetingOverview\", \"meetingContent\", \"decisions\"]")
    private List<String> sectionOrders;

    @Schema(description = "결정 사항 / Decisions", example = "[\"다음 주까지 API 설계 완료\", \"프론트엔드 연동 테스트 시작\"]")
    private List<String> decisions;

    @Schema(description = "사용자 정의 필드 (Map) / Custom fields", example = "{\"하이\": \"추가 정보\"}")
    private Map<String, Object> customFields;

    /**
     * Converts to Service DTO.
     *
     * @param objectMapper ObjectMapper for converting customFields to JsonNode
     * @return MinutesUpdateRequestDto
     */
    public MinutesUpdateRequestDto toDto(ObjectMapper objectMapper) {
        return MinutesUpdateRequestDto.builder()
                .title(title)
                .summary(summary)
                .fullContent(fullContent)
                .templateName(templateName)
                .meetingAt(meetingAt)
                .participants(participants)
                .schedules(schedules != null ? schedules.stream()
                        .map(ScheduleUpdateRequest::toDto)
                        .collect(Collectors.toList()) : null)
                .departmentName(departmentName)
                .logPosition(logPosition)
                .author(author)
                .companyHeaderCenterText(companyHeaderCenterText)
                .documentSeparatorStyle(documentSeparatorStyle)
                .meetingOverview(meetingOverview)
                .meetingContent(meetingContent)
                .remarks(remarks)
                .sectionOrders(sectionOrders)
                .decisions(decisions)
                .additionalFieldsJson(convertCustomFieldsToJsonNode(objectMapper))
                .build();
    }

    private com.fasterxml.jackson.databind.JsonNode convertCustomFieldsToJsonNode(ObjectMapper objectMapper) {
        if (customFields == null || customFields.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.valueToTree(customFields);
        } catch (Exception e) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Failed to convert custom fields to JSON", e);
        }
    }
}
