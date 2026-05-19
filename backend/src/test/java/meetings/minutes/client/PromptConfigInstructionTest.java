package meetings.minutes.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.template.entity.MinutesTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PromptConfigInstructionTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("필드별 instruction이 있으면 기본 프롬프트 문구보다 우선 적용된다")
    void generate_usesFieldInstructionsWhenPresent() {
        ObjectNode fieldInstructionsJson = objectMapper.createObjectNode();
        fieldInstructionsJson.put("useSummary", "결론 기준으로 세 줄 이내로 요약하십시오.");

        ObjectNode customField = objectMapper.createObjectNode();
        customField.put("name", "인사이트");
        customField.put("type", "text");
        customField.put("instruction", "실행 가능한 개선 포인트만 정리하십시오.");

        MinutesTemplate template = MinutesTemplate.builder()
                .name("Instruction Template")
                .useTitle(true)
                .useSummary(true)
                .useParticipants(false)
                .useMeetingContent(false)
                .useDecisions(false)
                .useFutureSchedule(false)
                .fieldInstructionsJson(fieldInstructionsJson)
                .fieldsSchemaJson(objectMapper.createArrayNode().add(customField))
                .build();

        String prompt = PromptConfig.builder()
                .role("You are a professional meeting minutes writer.")
                .template(template)
                .transcript(List.of())
                .baseDate(LocalDateTime.of(2026, 4, 6, 10, 0).toLocalDate())
                .meetingDateTime(LocalDateTime.of(2026, 4, 6, 10, 0))
                .build()
                .generate();

        assertThat(prompt).contains("결론 기준으로 세 줄 이내로 요약하십시오.");
        assertThat(prompt).contains("실행 가능한 개선 포인트만 정리하십시오.");
    }

    @Test
    @DisplayName("비고가 기본 필드로 켜지면 프롬프트 스키마에 remarks가 포함된다")
    void generate_includesRemarksSchemaWhenRemarksIsEnabled() {
        ObjectNode fieldInstructionsJson = objectMapper.createObjectNode();
        fieldInstructionsJson.put("useRemarks", "특이사항과 후속 참고 내용을 간결하게 작성하십시오.");

        MinutesTemplate template = MinutesTemplate.builder()
                .name("Remarks Template")
                .useTitle(false)
                .useSummary(false)
                .useParticipants(false)
                .useMeetingContent(false)
                .useDecisions(false)
                .useFutureSchedule(false)
                .useRemarks(true)
                .fieldInstructionsJson(fieldInstructionsJson)
                .build();

        String prompt = PromptConfig.builder()
                .role("You are a professional meeting minutes writer.")
                .template(template)
                .transcript(List.of())
                .baseDate(LocalDateTime.of(2026, 4, 6, 10, 0).toLocalDate())
                .meetingDateTime(LocalDateTime.of(2026, 4, 6, 10, 0))
                .build()
                .generate();

        assertThat(prompt).contains("#비고");
        assertThat(prompt).contains("특이사항과 후속 참고 내용을 간결하게 작성하십시오.");
        assertThat(prompt).contains("\"remarks\": \"String\"");
        assertThat(prompt).doesNotContain("\"비고\": \"전사내용");
    }
}
