package meetings.minutes.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import meetings.template.entity.MinutesTemplate;
import meetings.stt.service.model.SttSegmentDto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 회의록 생성을 위한 시스템 프롬프트를 구성하는 헬퍼 클래스.
 * 
 * <p>
 * 맥락: 템플릿 설정 및 회의 정보를 기반으로 AI에게 전달할 구체적인 지시사항을 동적으로 생성한다.
 * MinutesAiService에서 AI 모델을 호출하기 전, 프롬프트를 준비하는 과정에서 사용된다.
 * 
 * <p>
 * 책임:
 * <ul>
 * <li>사용자 지정 필드 및 템플릿 설정(활성 섹션 등)을 프롬프트에 반영</li>
 * <li>전사 내용(transcript) 및 회의 일시 정보를 컨텍스트로 포함</li>
 * <li>AI 응답 형식을 정의하는 엄격한 JSON 스키마 동적 생성</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: MinutesTemplate + SttSegmentDto -> PromptConfig -> 시스템 프롬프트 문자열
 */
@Slf4j
@Builder
public class PromptConfig {

    private static final Pattern SPEAKER_LABEL_PATTERN = Pattern.compile("(?i)^speaker[_-]?(\\d+)$");

    private final String role;
    private final MinutesTemplate template;
    private final List<SttSegmentDto> transcript;
    private final LocalDate baseDate;
    private final LocalDateTime meetingDateTime;

    /**
     * Generates the final system prompt string.
     * 
     * @return A formatted string containing all context and instructions.
     */
    public String generate() {
        List<String> parts = new ArrayList<>();

        // Role Definition
        parts.add("## 역할: 회의록 데이터 구조화 전문가");
        parts.add("사용자가 입력한 회의 전사 내용을 분석하고, '#'으로 시작하는 태그에 따라 정보를 추출하여 지정된 JSON 형식으로 응답하십시오.");
        parts.add("내용은 거짓말로 꾸지지말고 결과를 보는 사람이 회의 내용을 한번에 이해할 수 있게 끔 최대한 자세하게 추출하십시오.");

        // Context Section
        parts.add("## 기준 정보");
        parts.add("- 회의 일시: " + (meetingDateTime != null ? meetingDateTime.toString() : baseDate.toString()));

        // Transcript Section
        parts.add("## 전사 내용");
        parts.add("아래는 회의 전사 내용입니다:");
        try {
            ObjectMapper mapper = new ObjectMapper();
            List<SttSegmentDto> normalizedTranscript = normalizeTranscriptSpeakers(transcript);
            String jsonTranscript = mapper.writeValueAsString(
                    Collections.singletonMap("transcript", normalizedTranscript));
            parts.add(jsonTranscript);

        } catch (Exception e) {
            parts.add("전사 내용 파싱 실패.");
        }

        // Tag Mapping Rules (Dynamic based on flags)
        parts.add("## 태그 매핑 규칙");
        int ruleNum = 1;

        log.debug("templatedebug = {}", template.getUseTitle());
        log.debug("templatedebug = {}", template);

        // Title is always required
        if (Boolean.TRUE.equals(template.getUseTitle())) {
            parts.add(ruleNum++ + ". #제목: "
                    + resolveFieldInstruction("useTitle", "회의의 핵심 주제를 반영한 제목을 'title' 키에 할당하십시오."));
        }

        // Participants
        if (Boolean.TRUE.equals(template.getUseParticipants())) {
            parts.add(ruleNum++ + ". #참석자: "
                    + resolveFieldInstruction("useParticipants", "회의 참석자 이름을 'participants' 리스트에 할당하십시오."));
        }

        // Summary
        if (Boolean.TRUE.equals(template.getUseSummary())) {
            parts.add(ruleNum++ + ". #주요요약: "
                    + resolveFieldInstruction("useSummary", "회의 결과 중심 핵심 요약을 'summary' 키에 할당하십시오."));
        }

        if (Boolean.TRUE.equals(template.getUseMeetingContent())) {
            parts.add(ruleNum++ + ". #회의내용: "
                    + resolveFieldInstruction("useMeetingContent",
                            "회의 과정 중심 맥락(논의 흐름, 결정 배경, 실행 과제, 보류 이슈)을 번호 목록 형식으로 'meetingContent' 키에 할당하십시오."));
        }

        // Decisions (결정사항 - 일정과 무관한 합의된 사항)
        if (Boolean.TRUE.equals(template.getUseDecisions())) {
            parts.add(ruleNum++ + ". #결정사항: "
                    + resolveFieldInstruction("useDecisions",
                            "회의에서 합의된 결정 사항을 'decisions' 리스트에 할당하십시오. (일정/할일과 무관하게 합의된 모든 사항)"));
        }

        // Future Schedule
        if (Boolean.TRUE.equals(template.getUseFutureSchedule())) {
            parts.add(ruleNum++ + ". #일정: "
                    + resolveFieldInstruction("useFutureSchedule", "향후 일정 및 후속 실행 과제를 'schedules' 배열로 추출하십시오."));
        }

        if (Boolean.TRUE.equals(template.getUseRemarks())) {
            parts.add(ruleNum++ + ". #비고: "
                    + resolveFieldInstruction("useRemarks", "회의록에 덧붙일 특이사항, 참고 사항, 후속 공유 내용을 'remarks' 키에 할당하십시오."));
        }

        log.debug("parts 정보", parts.toString());

        // Custom Fields from fieldsSchemaJson
        JsonNode fieldsSchema = template.getFieldsSchemaJson();
        if (fieldsSchema != null && fieldsSchema.isArray()) {
            for (JsonNode field : fieldsSchema) {
                String fieldName = field.path("name").asText();
                if (!fieldName.isEmpty()) {
                    parts.add(ruleNum++ + ". #" + fieldName + ": "
                            + resolveCustomFieldInstruction(field,
                                    "전사 내용에서 '" + fieldName + "'에 해당하는 정보를 추론하여 '" + fieldName + "' 키에 할당하십시오."));
                }
            }
        }

        // Extraction Instructions
        parts.add("## 추출 지침");

        if (Boolean.TRUE.equals(template.getUseTitle())) {
            parts.add("#제목");
            parts.add("- 회의의 핵심 주제를 반영하여 명확한 제목을 생성하십시오.");
        }

        if (Boolean.TRUE.equals(template.getUseParticipants())) {
            parts.add("#참석자");
            parts.add("- 회의에 참석한 모든 인원의 이름을 추출하십시오.");
        }

        if (Boolean.TRUE.equals(template.getUseSummary())) {
            parts.add("#주요요약");
            parts.add("- 회의 결과 중심 핵심 결론/합의 사항을 회의 길이와 정보량에 맞게 충분히 요약하십시오.");
            parts.add("- 논의 과정 상세는 제외하고, 최종 상태를 빠르게 파악할 수 있게 작성하십시오.");
            parts.add("- 출력 형식은 반드시 '1. ...\\n2. ...\\n3. ...' 형태를 유지하십시오.");
            parts.add("### 주요요약 출력 예시");
            parts.add("출력 예시:");
            parts.add("1. 4분기 마케팅 예산은 즉시 2억 원 증액 대신 1.6억 원 단계 집행으로 결정했다.");
            parts.add("2. 채널 전략은 퍼포먼스 광고 비중을 낮추고 B2B 웨비나 중심으로 전환하기로 합의했다.");
            parts.add("3. 파일럿 2주 성과(CVR, CAC) 확인 후 잔여 예산 증액 여부를 재심의하기로 했다.");
        }

        if (Boolean.TRUE.equals(template.getUseMeetingContent())) {
            parts.add("#회의내용");
            parts.add("- 아래 구조를 따르되, 안건이 여러 개인 경우 안건 단위로 1., 2., 3. ... 순번을 늘려 작성하십시오.");
            parts.add("- 각 안건은 반드시 다음 4개 하위 항목을 모두 포함하십시오: 논의 흐름, 의사결정 배경, 실행 과제, 보류 이슈.");
            parts.add("- 출력 형식 예: '1. 안건 제목\\n\\n    - 논의 흐름: ...\\n\\n    - 의사결정 배경: ...\\n\\n    - 실행 과제: ...\\n\\n    - 보류 이슈: ...\\n\\n2. 다음 안건 제목 ...'");
            parts.add("- 가독성을 위해 각 하위 항목(논의 흐름/의사결정 배경/실행 과제/보류 이슈) 사이에는 반드시 빈 줄을 한 줄씩 넣으십시오.");
            parts.add("- 논의 흐름에는 참석자 간 의견 대립, 대안 제시, 협의 과정을 논리적 또는 시간 순서대로 구체적으로 기술하십시오.");
            parts.add("- 추상 표현을 피하고, 원문에 나온 수치, 부서명, 서비스명, 제품명 같은 고유명사를 가능한 한 포함하십시오.");
            parts.add("- 의사결정 배경에는 결론 도달의 핵심 논거와 데이터 지표, 예산/일정/리소스 등 제약 조건의 인과 관계를 명확히 쓰십시오.");
            parts.add("- 실행 과제는 가능한 한 누가(담당자), 언제까지(기한), 무엇을(작업 내용) 수행하는지 드러나게 작성하십시오.");
            parts.add("- 보류 이슈에는 미결 사항, 추가 조사 필요 데이터, 잠재 리스크를 구체적으로 작성하십시오.");
            parts.add("### 회의내용 출력 예시 (Few-shot)");
            parts.add("입력 예시: 마케팅팀은 4분기 신제품 캠페인 예산을 2억 원으로 증액 요청했고, 재무팀은 분기 한도(1.4억 원) 초과를 이유로 반대했다. 영업팀은 B2B 웨비나 전환 시 CAC를 낮출 수 있다고 제안했다. 최종적으로 1.6억 원 집행과 2주 파일럿 운영 후 잔여 예산 재심의를 합의했다.");
            parts.add("출력 예시:");
            parts.add("""
                    1. 신제품 마케팅 예산 조정

                        - 논의 흐름: 마케팅팀은 신규 리드 확보 목표 달성을 위해 기존 1.2억 원에서 2억 원 증액을 요청했다. 재무팀은 4분기 마케팅 한도 1.4억 원과 타 부서 집행 계획을 근거로 즉시 증액에 반대했다. 영업팀은 퍼포먼스 광고 비중을 낮추고 B2B 웨비나 중심으로 채널 믹스를 바꾸는 대안을 제시했다.

                        - 의사결정 배경: 최근 2개 분기 CAC 상승과 예산 한도 제약을 동시에 고려해, 전면 증액(2억 원) 대신 1.6억 원의 단계 집행이 리스크 대비 효율적이라고 판단했다.

                        - 실행 과제: 마케팅팀장은 2주 내 채널별 집행안과 KPI 목표를 재작성해 제출한다. 재무팀은 동일 기간 내 추가 2천만 원 집행 가능 여부를 재검토한다.

                        - 보류 이슈: 파일럿 2주 성과 데이터(CVR, CAC)가 확보되기 전 최종 증액 여부는 확정하지 않고 차기 회의로 이월한다.

                    2. 웨비나 전환 성과 측정 기준 확정

                        - 논의 흐름: 영업팀은 웨비나 등록률과 데모 신청 전환율을 핵심 지표로 보자고 제안했고, 마케팅팀은 채널별 CAC 비교를 함께 봐야 한다고 보완 의견을 냈다. 데이터팀은 주 단위 리포트 자동화를 위해 지표 정의를 먼저 고정해야 한다고 요청했다.

                        - 의사결정 배경: 부서마다 성과 판단 기준이 달라 실행 결과 해석이 엇갈릴 위험이 있어, 공통 KPI를 먼저 합의해야 파일럿 결과를 동일 기준으로 평가할 수 있다고 판단했다.

                        - 실행 과제: 데이터팀은 이번 주 금요일까지 KPI 대시보드 초안을 작성한다. 마케팅팀과 영업팀은 다음 회의 전까지 지표 계산식 검토 의견을 제출한다.

                        - 보류 이슈: CRM 이벤트 누락 구간의 데이터 신뢰도는 보정 방식 검토 후 다음 회의에서 최종 확정한다.
                    """);
        }

        if (Boolean.TRUE.equals(template.getUseDecisions())) {
            parts.add("#결정사항");
            parts.add("- 회의에서 논의된 주요 결정 사항 및 합의된 내용을 추출하십시오.");
            parts.add("- 향후 일정과 무관하게 합의된 모든 사항을 포함하십시오.");
        }

        if (Boolean.TRUE.equals(template.getUseFutureSchedule())) {
            parts.add("#일정");
            parts.add("- 향후 일정(후속 실행 과제)을 추출하십시오.");
            parts.add("- 각 일정에는 name(내용), due_at(마감일시), speaker(발화자), assignee(담당자), origin_text(원문)를 포함하십시오.");
        }

        if (Boolean.TRUE.equals(template.getUseRemarks())) {
            parts.add("#비고");
            parts.add("- 회의록 본문에 포함되지 않은 특이사항, 참고 사항, 후속 공유 내용을 간결하게 작성하십시오.");
        }

        // Custom Fields Instructions - MANDATORY
        if (fieldsSchema != null && fieldsSchema.isArray() && fieldsSchema.size() > 0) {
            parts.add("## ⚠️ 필수 커스텀 필드 (MANDATORY CUSTOM FIELDS)");
            parts.add("아래 커스텀 필드는 **반드시** JSON 응답의 최상위 키로 포함되어야 합니다.");
            parts.add("**주의**: 필드명이 한글이어도 JSON 키로 그대로 사용해야 합니다. 예: \"하이\": \"값\"");
            parts.add("");
            for (JsonNode field : fieldsSchema) {
                String fieldName = field.path("name").asText();
                boolean required = field.path("required").asBoolean(false);
                if (!fieldName.isEmpty()) {
                    parts.add("### 필수 필드: \"" + fieldName + "\"");
                    parts.add("- JSON 응답에 반드시 `\"" + fieldName + "\": \"추출된 값\"` 형태로 포함하십시오.");
                    parts.add("- 한글 필드명 \"" + fieldName + "\"을 영어로 번역하지 말고 그대로 사용하십시오.");
                    parts.add("- 전사 내용에서 '" + fieldName + "'과 관련된 정보를 추출하거나 추론하십시오.");
                    parts.add("- 정보가 없으면 `\"" + fieldName + "\": \"정보 없음\"` 으로 반환하십시오.");
                    parts.add("- ⛔ 이 필드가 JSON에 없으면 오류입니다. 절대 생략 금지!");
                }
            }
        }

        // Dynamic JSON Schema Generation
        parts.add("## 응답 JSON 스키마 (엄격 준수)");
        parts.add(buildJsonSchema());

        // Constraints
        parts.add("## 제약 사항");
        parts.add("- 데이터가 없는 경우 리스트는 빈 배열([]), 문자열은 null 또는 \"정보 없음\"으로 처리하십시오.");
        parts.add("- 마크다운 코드 블록(```json) 없이 순수 JSON 문자열만 반환하십시오.");
        parts.add("- 날짜/시간 형식은 'YYYY-MM-DD HH:mm' 또는 ISO 8601 형식을 사용하십시오.");
        parts.add("- 반드시 유효한 JSON 형식으로 응답하십시오.");

        // Mandatory custom fields reminder
        if (fieldsSchema != null && fieldsSchema.isArray() && fieldsSchema.size() > 0) {
            StringBuilder fieldNames = new StringBuilder();
            for (JsonNode field : fieldsSchema) {
                String name = field.path("name").asText();
                if (!name.isEmpty()) {
                    if (fieldNames.length() > 0)
                        fieldNames.append(", ");
                    fieldNames.append("'").append(name).append("'");
                }
            }
            parts.add("- ⚠️ **중요**: 다음 커스텀 필드는 반드시 응답 JSON에 포함해야 합니다: " + fieldNames);
        }

        return String.join("\n\n", parts);
    }

    private String resolveFieldInstruction(String fieldKey, String fallbackInstruction) {
        JsonNode fieldInstructions = template.getFieldInstructionsJson();
        if (fieldInstructions == null || !fieldInstructions.isObject()) {
            return fallbackInstruction;
        }

        String resolvedInstruction = fieldInstructions.path(fieldKey).asText("").trim();
        if (resolvedInstruction.isEmpty()) {
            return fallbackInstruction;
        }

        return resolvedInstruction;
    }

    private String resolveCustomFieldInstruction(JsonNode field, String fallbackInstruction) {
        String resolvedInstruction = field.path("instruction").asText("").trim();
        if (resolvedInstruction.isEmpty()) {
            return fallbackInstruction;
        }
        return resolvedInstruction;
    }

    /**
     * Builds the JSON schema string dynamically based on template flags.
     * 
     * @return JSON schema as a formatted string
     */
    private String buildJsonSchema() {
        List<String> schemaLines = new ArrayList<>();
        schemaLines.add("{");

        List<String> fields = new ArrayList<>();
        JsonNode fieldsSchema = template.getFieldsSchemaJson();

        String fieldsSchemaType = fieldsSchema == null ? "null" : fieldsSchema.getNodeType().name();
        int fieldsSchemaArraySize = fieldsSchema != null && fieldsSchema.isArray() ? fieldsSchema.size() : -1;

        log.debug(
                "[PromptConfig.buildJsonSchema] start: useTitle={}, useParticipants={}, useSummary={}, useMeetingContent={}, useDecisions={}, useFutureSchedule={}, useRemarks={}, fieldsSchemaType={}, fieldsSchemaArraySize={}",
                template.getUseTitle(),
                template.getUseParticipants(),
                template.getUseSummary(),
                template.getUseMeetingContent(),
                template.getUseDecisions(),
                template.getUseFutureSchedule(),
                template.getUseRemarks(),
                fieldsSchemaType,
                fieldsSchemaArraySize);

        // Always include title
        if (Boolean.TRUE.equals(template.getUseTitle())) {
            fields.add("  \"title\": \"String\"");
            log.debug("[PromptConfig.buildJsonSchema] added field: title");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: title (useTitle={})", template.getUseTitle());
        }

        // Participants
        if (Boolean.TRUE.equals(template.getUseParticipants())) {
            fields.add("  \"participants\": [\"String\"]");
            log.debug("[PromptConfig.buildJsonSchema] added field: participants");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: participants (useParticipants={})",
                    template.getUseParticipants());
        }

        // Summary
        if (Boolean.TRUE.equals(template.getUseSummary())) {
            fields.add("  \"summary\": \"String\"");
            log.debug("[PromptConfig.buildJsonSchema] added field: summary");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: summary (useSummary={})",
                    template.getUseSummary());
        }

        if (Boolean.TRUE.equals(template.getUseMeetingContent())) {
            fields.add("  \"meetingContent\": \"String\"");
            log.debug("[PromptConfig.buildJsonSchema] added field: meetingContent");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: meetingContent (useMeetingContent={})",
                    template.getUseMeetingContent());
        }

        // Decisions
        if (Boolean.TRUE.equals(template.getUseDecisions())) {
            fields.add("  \"decisions\": [\"String\"]");
            log.debug("[PromptConfig.buildJsonSchema] added field: decisions");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: decisions (useDecisions={})",
                    template.getUseDecisions());
        }

        // Schedules
        if (Boolean.TRUE.equals(template.getUseFutureSchedule())) {
            fields.add("  \"schedules\": [\n" +
                    "    {\n" +
                    "      \"name\": \"일정/할일 내용\",\n" +
                    "      \"due_at\": \"YYYY-MM-DD HH:mm (추론 불가시 null)\",\n" +
                    "      \"speaker\": \"발화자\",\n" +
                    "      \"assignee\": \"담당자 (없으면 null)\",\n" +
                    "      \"origin_text\": \"원문 문장\"\n" +
                    "    }\n" +
                    "  ]");
            log.debug("[PromptConfig.buildJsonSchema] added field: schedules");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: schedules (useFutureSchedule={})",
                    template.getUseFutureSchedule());
        }

        if (Boolean.TRUE.equals(template.getUseRemarks())) {
            fields.add("  \"remarks\": \"String\"");
            log.debug("[PromptConfig.buildJsonSchema] added field: remarks");
        } else {
            log.debug("[PromptConfig.buildJsonSchema] skipped field: remarks (useRemarks={})",
                    template.getUseRemarks());
        }

        // Custom Fields - 동적 필드 (스키마에 직접 추론 지시 포함)
        if (fieldsSchema == null) {
            log.debug("[PromptConfig.buildJsonSchema] skipped custom fields: fieldsSchemaJson is null");
        } else if (!fieldsSchema.isArray()) {
            log.debug("[PromptConfig.buildJsonSchema] skipped custom fields: fieldsSchemaJson is not array (type={})",
                    fieldsSchema.getNodeType());
        } else {
            for (JsonNode field : fieldsSchema) {
                String fieldName = field.path("name").asText();
                String fieldType = field.path("type").asText("text");
                if (!fieldName.isEmpty()) {
                    if ("array".equals(fieldType)) {
                        fields.add("  \"" + fieldName + "\": [\"전사내용에서 '" + fieldName + "'과 관련된 항목들을 추론하여 채우기\"]");
                        log.debug("[PromptConfig.buildJsonSchema] added custom array field: {}", fieldName);
                    } else {
                        fields.add("  \"" + fieldName + "\": \"전사내용에서 '" + fieldName + "'을 추론하여 채우기 (없으면 '정보 없음')\"");
                        log.debug("[PromptConfig.buildJsonSchema] added custom text field: {}", fieldName);
                    }
                } else {
                    log.debug("[PromptConfig.buildJsonSchema] skipped custom field with empty name: {}", field);
                }
            }
        }

        schemaLines.add(String.join(",\n", fields));
        schemaLines.add("}");

        String finalSchema = String.join("\n", schemaLines);
        log.debug("[PromptConfig.buildJsonSchema] done: fieldCount={}, schema=\n{}", fields.size(), finalSchema);
        return finalSchema;
    }

    private List<SttSegmentDto> normalizeTranscriptSpeakers(List<SttSegmentDto> originalTranscript) {
        if (originalTranscript == null || originalTranscript.isEmpty()) {
            return originalTranscript;
        }

        List<SttSegmentDto> normalized = new ArrayList<>();
        for (SttSegmentDto segment : originalTranscript) {
            if (segment == null) {
                normalized.add(null);
                continue;
            }

            String normalizedSpeaker = normalizeSpeakerLabel(segment.getSpeaker());
            SttSegmentDto normalizedSegment = SttSegmentDto.builder()
                    .id(segment.getId())
                    .start(segment.getStart())
                    .end(segment.getEnd())
                    .text(segment.getText())
                    .speaker(normalizedSpeaker)
                    .build();
            normalized.add(normalizedSegment);
        }

        return normalized;
    }

    private String normalizeSpeakerLabel(String speaker) {
        if (speaker == null || speaker.isBlank()) {
            return speaker;
        }

        Matcher matcher = SPEAKER_LABEL_PATTERN.matcher(speaker);
        if (!matcher.matches()) {
            return speaker;
        }

        try {
            int parsedNumber = Integer.parseInt(matcher.group(1));
            return "화자 " + (parsedNumber + 1);
        } catch (NumberFormatException e) {
            return speaker;
        }
    }
}
