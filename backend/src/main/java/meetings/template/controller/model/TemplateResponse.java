package meetings.template.controller.model;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.template.entity.LogoPosition;
import meetings.template.service.model.TemplateDto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for meeting minutes template.
 * 
 * <p>
 * This DTO represents the HTTP response body for template operations.
 * It contains all template information including configuration and metadata.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateResponse {

    @Schema(description = "템플릿 ID / Template ID", example = "1")
    private Long id;

    @Schema(description = "회사 ID / Company ID", example = "1")
    private Long companyId;

    @Schema(description = "카테고리 ID / Category ID", example = "1")
    private Long categoryId;

    @Schema(description = "카테고리명 / Category name", example = "마플회의록")
    private String categoryName;

    @Schema(description = "부서 ID / Department ID (null이면 회사 전체 템플릿) / Department ID (null for company-wide template)", example = "1")
    private Long departmentId;

    @Schema(description = "부서 이름 / Department name", example = "개발팀")
    private String departmentName;

    @Schema(description = "템플릿 이름 / Template name", example = "프로젝트 회의")
    private String name;

    @Schema(description = "템플릿 설명 / Template description", example = "양식에 대한 설명을 입력하세요")
    private String description;

    @Schema(description = "템플릿 레벨 유저 메시지 / Template-level user prompt", example = "회의 내용을 선택한 양식에 맞춰 정리해 주세요.")
    private String prompt;

    @Schema(description = "로고 위치 / Logo position", example = "TOP_LEFT")
    private LogoPosition logPosition;

    @Schema(description = "문서 중앙 보조 문구 / Center document subtitle", example = "플레이콘 회의 기록 문서")
    private String companyHeaderCenterText;

    @Schema(description = "문서 메타 하단 구분선 스타일 / Document separator style", example = "DOTTED")
    private DocumentSeparatorStyle documentSeparatorStyle;

    @Schema(description = "회의록 수신자 이메일 목록 / List of email addresses to receive meeting minutes", example = "[\"admin@example.com\"]")
    private List<String> emailRecipients;

    @Schema(description = "의제/순서 목록 / Ordered list of agenda items", example = "[\"회의 개요\", \"결정 사항\", \"다음 일정\"]")
    private List<String> orders;

    @Schema(description = "로고 파일 URL / Logo file URL", example = "/media/companies/1/templates/1/logos/logo.png")
    private String logoFileUrl;

    @Schema(description = "기본 템플릿 여부 / Whether this is the default template", example = "false")
    private Boolean isDefault;

    @Schema(description = "회의 개요 섹션 사용 여부 (Deprecated) / Whether to include meeting overview section (Deprecated)", example = "false", deprecated = true)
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

    @Schema(description = "동적 필드 스키마 JSON / JSON schema for dynamic custom fields")
    private JsonNode fieldsSchemaJson;

    @Schema(description = "기본 필드별 instruction JSON / Field-level instructions for built-in template fields")
    private JsonNode fieldInstructionsJson;

    @Schema(description = "생성 일시 / Creation timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시 / Last update timestamp", example = "2024-01-20T14:45:00")
    private LocalDateTime updatedAt;

    /**
     * 서비스 DTO를 API 응답 DTO로 변환한다.
     *
     * <p>
     * 호출자/맥락: 템플릿 생성/조회/수정/목록 컨트롤러 응답 직전에 호출되어, 서비스 계층 모델을 외부 계약 형식으로 맞춘다.
     *
     * <p>
     * 데이터 흐름: TemplateService 계층의 {@link TemplateDto} -> 필드 매핑 -> HTTP body 직렬화.
     *
     * <p>
     * 부작용: 없음.
     *
     * <p>
     * 반환값: API 소비자가 사용하는 {@link TemplateResponse} 객체.
     *
     * <p>
     * 아주 친절한 설명: 응답은 useMeetingOverview와 useMeetingContent를 각각 독립 필드로 제공한다.
     * 그래서 클라이언트는 어떤 필드를 켜고 끌지 명시적으로 확인할 수 있다. 이 구조는 화면 토글 상태와
     * API 계약을 1:1로 맞추는 데 도움이 된다.
     *
     * @param dto 템플릿 서비스 결과 DTO (null 불가)
     * @return API 응답 직렬화용 DTO
     */
    public static TemplateResponse of(TemplateDto dto) {
        return TemplateResponse.builder()
                .id(dto.getId())
                .companyId(dto.getCompanyId())
                .categoryId(dto.getCategoryId())
                .categoryName(dto.getCategoryName())
                .departmentId(dto.getDepartmentId())
                .departmentName(dto.getDepartmentName())
                .name(dto.getName())
                .description(dto.getDescription())
                .prompt(dto.getPrompt())
                .logPosition(dto.getLogPosition())
                .companyHeaderCenterText(dto.getCompanyHeaderCenterText())
                .documentSeparatorStyle(dto.getDocumentSeparatorStyle())
                .emailRecipients(dto.getEmailRecipients())
                .orders(dto.getOrders())
                .logoFileUrl(dto.getLogoFileUrl())
                .isDefault(dto.getIsDefault())
                .useMeetingOverview(dto.getUseMeetingOverview())
                .useMeetingContent(dto.getUseMeetingContent())
                .useAuthor(dto.getUseAuthor())
                .useParticipants(dto.getUseParticipants())
                .useTitle(dto.getUseTitle())
                .useSummary(dto.getUseSummary())
                .useDecisions(dto.getUseDecisions())
                .useFutureSchedule(dto.getUseFutureSchedule())
                .useRemarks(dto.getUseRemarks())
                .useMeetingDate(dto.getUseMeetingDate())
                .fieldsSchemaJson(dto.getFieldsSchemaJson())
                .fieldInstructionsJson(dto.getFieldInstructionsJson())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
