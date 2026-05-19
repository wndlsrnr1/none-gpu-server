package meetings.template.controller.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.LogoPosition;
import meetings.template.service.model.TemplateCreateRequestDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Request DTO for creating a meeting minutes template.
 * 
 * <p>
 * This DTO represents the HTTP request body for the template creation endpoint.
 * It contains all fields needed to create a new template.
 * 
 * <p>
 * Key fields:
 * <ul>
 * <li>name: Template name (required, must be unique within company/department
 * scope)</li>
 * <li>departmentName: Department name (optional, if provided, template is
 * department-specific)</li>
 * <li>description: Template description (optional)</li>
 * <li>logPosition: Logo position in the document (required)</li>
 * <li>emailRecipients: List of email addresses to receive meeting minutes
 * (optional)</li>
 * <li>use* fields: Boolean flags for section/field inclusion (required)</li>
 * <li>fieldsSchemaJson: JSON schema for dynamic custom fields (optional)</li>
 * <li>isDefault: Whether to set as default template (optional, default:
 * false)</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCreateRequest {

    @Schema(description = "템플릿 이름 / Template name", example = "프로젝트 회의", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Template name is required")
    private String name;

    @Schema(description = "카테고리 ID / Category ID", example = "1")
    private Long categoryId;

    @Schema(description = "부서 이름 / Department name (부서별 템플릿인 경우) / Department name (if template is department-specific)", example = "개발팀")
    private String departmentName;

    @Schema(description = "템플릿 설명 / Template description", example = "양식에 대한 설명을 입력하세요")
    private String description;

    @Schema(description = "템플릿 레벨 유저 메시지 / Template-level user prompt", example = "회의 내용을 선택한 양식에 맞춰 정리해 주세요.")
    private String prompt;

    @Schema(description = "로고 파일 / Logo file")
    private MultipartFile logoFile;

    @Schema(description = "로고 위치 / Logo position", example = "TOP_LEFT", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Logo position is required")
    private LogoPosition logPosition;

    @Schema(description = "문서 중앙 보조 문구 / Center document subtitle", example = "플레이콘 회의 기록 문서")
    private String companyHeaderCenterText;

    @Schema(description = "문서 메타 하단 구분선 스타일 / Document separator style", example = "DOTTED")
    private DocumentSeparatorStyle documentSeparatorStyle;

    @Schema(description = "회의록 수신자 이메일 목록 (JSON 문자열) / List of email addresses to receive meeting minutes (JSON string)", example = "[\"admin@example.com\", \"manager@example.com\"]")
    private String emailRecipientsJson;

    @Schema(description = "의제/순서 목록 (JSON 문자열 또는 쉼표 구분 문자열). JSON 배열 형식을 권장합니다. / Agenda/order list (JSON string or comma-separated). JSON array format is recommended.", example = "[\"회의 개요\", \"결정 사항\", \"다음 일정\"]")
    private String ordersJson;

    @Schema(description = "회의 개요 섹션 사용 여부 (Deprecated, 신규 생성에서는 항상 false로 처리) / Whether to include meeting overview section (Deprecated, always treated as false for new templates)", example = "false", requiredMode = Schema.RequiredMode.REQUIRED, deprecated = true)
    private Boolean useMeetingOverview;

    @Schema(description = "회의 내용 섹션 사용 여부 / Whether to include meeting content section", example = "true")
    private Boolean useMeetingContent;

    @Schema(description = "작성자 필드 사용 여부 / Whether to include author field", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useAuthor is required")
    private Boolean useAuthor;

    @Schema(description = "참석자 섹션 사용 여부 / Whether to include attendees section", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useParticipants is required")
    private Boolean useParticipants;

    @Schema(description = "제목 필드 사용 여부 / Whether to include title field", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useTitle is required")
    private Boolean useTitle;

    @Schema(description = "주요 요약 섹션 사용 여부 / Whether to include key summary section", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useSummary is required")
    private Boolean useSummary;

    @Schema(description = "결정사항 섹션 사용 여부 / Whether to include decisions section", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useDecisions is required")
    private Boolean useDecisions;

    @Schema(description = "향후 일정 섹션 사용 여부 / Whether to include future schedule section", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useFutureSchedule is required")
    private Boolean useFutureSchedule;

    @Schema(description = "비고 섹션 사용 여부 / Whether to include remarks section", example = "true")
    private Boolean useRemarks;

    @Schema(description = "회의 날짜 필드 사용 여부 / Whether to include meeting date field", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "useMeetingDate is required")
    private Boolean useMeetingDate;

    @Schema(description = "동적 필드 스키마 JSON (JSON 문자열) / JSON schema for dynamic custom fields (JSON string)")
    private String fieldsSchemaJsonString;

    @Schema(description = "기본 필드별 instruction JSON (JSON 문자열) / JSON map of field-level instructions for built-in fields")
    private String fieldInstructionsJson;

    @Schema(description = "기본 템플릿으로 설정 여부 / Whether to set as default template", example = "false")
    private Boolean isDefault;

    @AssertTrue(message = "useMeetingOverview is required")
    private boolean isMeetingOverviewProvided() {
        return useMeetingOverview != null || useMeetingContent != null;
    }

    /**
     * 생성 요청 컨트롤러 DTO를 서비스 DTO로 변환한다.
     *
     * <p>
     * 호출자/맥락: {@code TemplateController#createTemplate}에서 multipart/form-data 요청을
     * 서비스 계층으로 전달하기 직전에 호출된다.
     *
     * <p>
     * 책임:
     * <ul>
     * <li>ordersJson, emailRecipientsJson, fieldsSchemaJsonString 파싱</li>
     * <li>useMeetingOverview, useMeetingContent 필드를 독립적으로 서비스 DTO에 전달</li>
     * <li>컨트롤러 입력 모델을 서비스 요청 모델로 매핑</li>
     * </ul>
     *
     * <p>
     * 데이터 흐름: HTTP multipart 필드 -> 문자열/JSON 파싱 -> 서비스 DTO 빌더 -> TemplateServiceImpl#createWithLogoFile.
     *
     * <p>
     * 부작용: 없음 (DTO 변환 전용). 잘못된 JSON 입력이 있으면 예외를 발생시켜 서비스 호출을 중단한다.
     *
     * <p>
     * 반환값: 서비스 계층에서 템플릿 생성에 사용하는 {@link TemplateCreateRequestDto}.
     *
     * <p>
     * 아주 친절한 설명: useMeetingOverview와 useMeetingContent는 각각 다른 섹션 토글이다.
     * 이 메서드는 둘을 합치거나 덮어쓰지 않고 그대로 전달한다. 그래서 클라이언트가 두 토글을 각각
     * 제어할 수 있고, 서비스 계층에서 필드별 정책을 명확하게 적용할 수 있다.
     *
     * @param objectMapper JSON 문자열 파싱에 사용하는 ObjectMapper (null 불가)
     * @return 컨트롤러 요청을 서비스 규격으로 변환한 DTO
     * @throws ClientException emailRecipientsJson, ordersJson, fieldsSchemaJsonString 파싱에 실패할 때
     */
    public TemplateCreateRequestDto toDto(ObjectMapper objectMapper) {
        // Parse emailRecipientsJson
        List<String> emailRecipients = new ArrayList<>();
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

        List<String> orders = new ArrayList<>();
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

        return TemplateCreateRequestDto.builder()
                .categoryId(categoryId)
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
                .isDefault(isDefault != null ? isDefault : false)
                .build();
    }
}
