package meetings.template.controller.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.LogoPosition;
import meetings.template.service.model.TemplateUpdateRequestDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Request DTO for updating a meeting minutes template.
 * 
 * <p>
 * This DTO represents the HTTP request body for the template update endpoint.
 * It contains all fields that can be updated in an existing template.
 * 
 * <p>
 * Key characteristics:
 * <ul>
 * <li>All fields are optional (null values are ignored, existing values are
 * preserved)</li>
 * <li>Supports partial updates (only provided fields are updated)</li>
 * <li>Name uniqueness is validated excluding the current template</li>
 * <li>Department can be changed (company-wide to department-specific, or vice
 * versa)</li>
 * </ul>
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>name: Template name (optional, must be unique within company/department
 * scope if changed)</li>
 * <li>departmentName: Department name (optional, can be changed or removed by
 * setting to null)</li>
 * <li>description: Template description (optional)</li>
 * <li>logPosition: Logo position in the document (optional)</li>
 * <li>emailRecipients: List of email addresses to receive meeting minutes
 * (optional)</li>
 * <li>use* fields: Boolean flags for section/field inclusion (optional)</li>
 * <li>fieldsSchemaJson: JSON schema for dynamic custom fields (optional)</li>
 * <li>isDefault: Whether to set as default template (optional)</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateUpdateRequest {

    @Schema(description = "템플릿 이름 / Template name", example = "프로젝트 회의")
    private String name;

    @Schema(description = "카테고리 ID / Category ID", example = "1")
    private Long categoryId;

    @Schema(description = "카테고리 연결 해제 여부 / Whether to clear selected category", example = "false")
    private Boolean clearCategory;

    @Schema(description = "부서 이름 (null로 설정 시 회사 전체 템플릿으로 변경) / Department name (set to null to change to company-wide template)", example = "개발팀")
    private String departmentName;

    @Schema(description = "템플릿 설명 / Template description", example = "양식에 대한 설명을 입력하세요")
    private String description;

    @Schema(description = "템플릿 레벨 유저 메시지 / Template-level user prompt", example = "회의 내용을 선택한 양식에 맞춰 정리해 주세요.")
    private String prompt;

    @Schema(description = "로고 파일 / Logo file")
    private MultipartFile logoFile;

    @Schema(description = "로고 위치 / Logo position", example = "TOP_LEFT")
    private LogoPosition logPosition;

    @Schema(description = "문서 중앙 보조 문구 / Center document subtitle", example = "플레이콘 회의 기록 문서")
    private String companyHeaderCenterText;

    @Schema(description = "문서 메타 하단 구분선 스타일 / Document separator style", example = "DOTTED")
    private DocumentSeparatorStyle documentSeparatorStyle;

    @Schema(description = "회의록 수신자 이메일 목록 (JSON 문자열) / List of email addresses to receive meeting minutes (JSON string)", example = "[\"admin@example.com\", \"manager@example.com\"]")
    private String emailRecipientsJson;

    @Schema(description = "의제/순서 목록 (JSON 문자열 또는 쉼표 구분 문자열). 빈 문자열 또는 '[]' 전송 시 기존 값이 유지됩니다. 비어 있지 않은 배열 전송 시 전체 교체됩니다. / Agenda/order list (JSON string or comma-separated). Sending an empty string or '[]' preserves existing values. Sending a non-empty array replaces all values.", example = "[\"업데이트된 의제 1\", \"업데이트된 의제 2\"]")
    private String ordersJson;

    @Schema(description = "회의 개요 섹션 사용 여부 (Deprecated, 신규 저장에서는 항상 false로 처리) / Whether to include meeting overview section (Deprecated, always treated as false on save)", example = "false", deprecated = true)
    private Boolean useMeetingOverview;

    @Schema(description = "회의 내용 섹션 사용 여부 / Whether to include meeting content section", example = "true")
    private Boolean useMeetingContent;

    @Schema(description = "작성자 필드 사용 여부 / Whether to include author field", example = "true")
    private Boolean useAuthor;

    @Schema(description = "참석자 섹션 사용 여부 / Whether to include attendees section", example = "true")
    private Boolean useParticipants;

    @Schema(description = "제목 필드 사용 여부 / Whether to include title field", example = "true")
    private Boolean useTitle;

    @Schema(description = "주요 요약 섹션 사용 여부 / Whether to include key summary section", example = "true")
    private Boolean useSummary;

    @Schema(description = "결정사항 섹션 사용 여부 / Whether to include decisions section", example = "true")
    private Boolean useDecisions;

    @Schema(description = "향후 일정 섹션 사용 여부 / Whether to include future schedule section", example = "true")
    private Boolean useFutureSchedule;

    @Schema(description = "비고 섹션 사용 여부 / Whether to include remarks section", example = "true")
    private Boolean useRemarks;

    @Schema(description = "회의 날짜 필드 사용 여부 / Whether to include meeting date field", example = "true")
    private Boolean useMeetingDate;

    @Schema(description = "동적 필드 스키마 JSON (JSON 문자열) / JSON schema for dynamic custom fields (JSON string)")
    private String fieldsSchemaJsonString;

    @Schema(description = "기본 필드별 instruction JSON (JSON 문자열) / JSON map of field-level instructions for built-in fields")
    private String fieldInstructionsJson;

    @Schema(description = "기본 템플릿으로 설정 여부 / Whether to set as default template", example = "false")
    private Boolean isDefault;

    /**
     * 부분 수정 컨트롤러 DTO를 서비스 DTO로 변환한다.
     *
     * <p>
     * 호출자/맥락: {@code TemplateController#patchTemplate}에서 PATCH multipart 요청을 서비스 계층으로 넘기기 전에 호출된다.
     *
     * <p>
     * 데이터 흐름: HTTP 필드 -> JSON/문자열 파싱 -> 독립 필드 매핑(useMeetingOverview/useMeetingContent) -> 서비스 DTO 생성.
     *
     * <p>
     * 부작용: 없음. 입력 JSON 형식이 잘못되면 {@link ClientException}으로 요청을 중단한다.
     *
     * <p>
     * 반환값: 변경 대상 필드만 담긴 {@link TemplateUpdateRequestDto}. null 값은 서비스에서 "미변경"으로 해석된다.
     *
     * <p>
     * 아주 친절한 설명: PATCH에서는 "값 미전달"과 "값 false"를 구분해야 한다. 그래서 이 변환은 null을 유지해
     * 기존 템플릿 값을 보존할 수 있게 만든다. useMeetingOverview와 useMeetingContent도 각 필드를 독립적으로
     * 전달해, 클라이언트가 원하는 섹션 토글만 선택적으로 바꿀 수 있다.
     *
     * @param objectMapper JSON 문자열 파싱에 사용하는 ObjectMapper (null 불가)
     * @return PATCH 처리용 서비스 DTO
     * @throws ClientException emailRecipientsJson, ordersJson, fieldsSchemaJsonString 파싱에 실패할 때
     */
    public TemplateUpdateRequestDto toDto(ObjectMapper objectMapper) {
        // Parse emailRecipientsJson
        List<String> emailRecipients = null;
        if (emailRecipientsJson != null && !emailRecipientsJson.isBlank()) {
            try {
                // Try parsing as JSON array first
                emailRecipients = objectMapper.readValue(emailRecipientsJson, new TypeReference<List<String>>() {
                });
            } catch (Exception jsonException) {
                try {
                    // If JSON parsing fails, treat as comma-separated string
                    emailRecipients = Arrays.stream(emailRecipientsJson.split(","))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    throw new ClientException(ErrorCode.BAD_REQUEST,
                            "emailRecipientsJson must be a JSON array (e.g., [\"email1@example.com\", \"email2@example.com\"]) "
                                    +
                                    "or comma-separated string (e.g., \"email1@example.com,email2@example.com\"): "
                                    + e.getMessage(),
                            e);
                }
            }
        }

        // Parse fieldsSchemaJsonString
        JsonNode fieldsSchemaJson = null;
        if (fieldsSchemaJsonString != null && !fieldsSchemaJsonString.isBlank()) {
            try {
                fieldsSchemaJson = objectMapper.readTree(fieldsSchemaJsonString);
            } catch (Exception e) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Failed to parse fieldsSchemaJsonString: " + e.getMessage(), e);
            }
        }

        JsonNode parsedFieldInstructionsJson = null;
        if (fieldInstructionsJson != null && !fieldInstructionsJson.isBlank()) {
            try {
                parsedFieldInstructionsJson = objectMapper.readTree(fieldInstructionsJson);
            } catch (Exception e) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Failed to parse fieldInstructionsJson: " + e.getMessage(), e);
            }
        }

        List<String> orders = null;
        if (ordersJson != null && !ordersJson.isBlank()) {
            try {
                orders = objectMapper.readValue(ordersJson, new TypeReference<List<String>>() {
                });
            } catch (Exception jsonException) {
                try {
                    orders = Arrays.stream(ordersJson.split(","))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    throw new ClientException(ErrorCode.BAD_REQUEST,
                            "ordersJson must be a JSON array (e.g., [\"회의 개요\", \"결정 사항\"]) "
                                    + "or comma-separated string (e.g., \"회의 개요,결정 사항\"): " + e.getMessage(),
                            e);
                }
            }
        }

        return TemplateUpdateRequestDto.builder()
                .categoryId(categoryId)
                .clearCategory(clearCategory)
                .departmentName(departmentName)
                .name(name)
                .description(description)
                .prompt(prompt)
                .logPosition(logPosition)
                .companyHeaderCenterText(companyHeaderCenterText)
                .documentSeparatorStyle(documentSeparatorStyle)
                .emailRecipients(emailRecipients)
                .orders(orders)
                .useMeetingOverview(useMeetingOverview)
                .useMeetingContent(useMeetingContent)
                .useAuthor(useAuthor)
                .useParticipants(useParticipants)
                .useTitle(useTitle)
                .useSummary(useSummary)
                .useDecisions(useDecisions)
                .useFutureSchedule(useFutureSchedule)
                .useRemarks(useRemarks)
                .useMeetingDate(useMeetingDate)
                .fieldsSchemaJson(fieldsSchemaJson)
                .fieldInstructionsJson(parsedFieldInstructionsJson)
                .isDefault(isDefault)
                .build();
    }
}
