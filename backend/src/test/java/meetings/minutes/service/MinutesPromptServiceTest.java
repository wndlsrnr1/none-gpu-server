package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.entity.VendorConfig;
import meetings.template.entity.MinutesTemplate;
import meetings.stt.service.model.SttSegmentDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class MinutesPromptServiceTest {

        @InjectMocks
        private MinutesPromptService minutesPromptService;

        @Test
        @DisplayName("Should build user prompt from the selected template prompt")
        void createRequest_UsesSelectedTemplatePrompt() {
                // Given
                ObjectMapper mapper = new ObjectMapper();
                ObjectNode fieldInstructionsJson = mapper.createObjectNode();
                fieldInstructionsJson.put("useSummary", "결론 중심으로 세 문장 이내 작성");

                ObjectNode customField = mapper.createObjectNode();
                customField.put("name", "리스크");
                customField.put("type", "text");
                customField.put("instruction", "명시된 위험 요소만 추출");

                MinutesTemplate template = MinutesTemplate.builder()
                                .name("Template-Owned Prompt")
                                .prompt("선택한 템플릿의 유저 메시지로 회의록을 생성하십시오.")
                                .useTitle(true)
                                .useSummary(true)
                                .fieldInstructionsJson(fieldInstructionsJson)
                                .fieldsSchemaJson(mapper.createArrayNode().add(customField))
                                .build();

                VendorConfig vendorConfig = VendorConfig.builder()
                                .vendorName("Google")
                                .modelName("gemini-pro")
                                .config(mapper.createObjectNode())
                                .isActive(true)
                                .build();

                LocalDateTime meetingDateTime = LocalDateTime.of(2026, 4, 23, 14, 0);

                // When
                MinutesGenerationRequest request = minutesPromptService.createRequest(
                                template, List.of(), vendorConfig, meetingDateTime);

                // Then
                assertThat(request.getUserPrompt()).isEqualTo("선택한 템플릿의 유저 메시지로 회의록을 생성하십시오.");
                assertThat(request.getSystemPrompt()).contains("결론 중심으로 세 문장 이내 작성");
                assertThat(request.getSystemPrompt()).contains("명시된 위험 요소만 추출");
        }

        @Test
        @DisplayName("Should correctly construct request with all fields enabled")
        void createRequest_AllFieldsEnabled() {
                // Given
                MinutesTemplate template = MinutesTemplate.builder()
                                .name("Full Template")
                                .prompt("You are a helpful assistant.")
                                .useMeetingOverview(true)
                                .useMeetingContent(true)
                                .useTitle(true)
                                .useSummary(true)
                                .useDecisions(true)
                                .useFutureSchedule(true)
                                .useParticipants(true)
                                .build();

                ObjectMapper mapper = new ObjectMapper();
                ObjectNode configNode = mapper.createObjectNode();
                configNode.put("temperature", 0.7);

                VendorConfig vendorConfig = VendorConfig.builder()
                                .vendorName("Google")
                                .baseUrl("https://generativelanguage.googleapis.com/v1beta/models/")
                                .modelName("gemini-pro")
                                .config(configNode)
                                .isActive(true)
                                .build();

                SttSegmentDto segment1 = SttSegmentDto.builder()
                                .speaker("Speaker A")
                                .text("Let's decide on the budget.")
                                .start(0.0)
                                .end(10.0)
                                .build();
                SttSegmentDto segment2 = SttSegmentDto.builder()
                                .speaker("Speaker B")
                                .text("Agreed.")
                                .start(10.0)
                                .end(20.0)
                                .build();
                List<SttSegmentDto> transcript = List.of(segment1, segment2);

                LocalDateTime meetingDateTime = LocalDateTime.of(2026, 1, 5, 14, 0);

                // When
                MinutesGenerationRequest request = minutesPromptService.createRequest(
                                template, transcript, vendorConfig, meetingDateTime);

                // Then
                String systemPromptResult = request.getSystemPrompt();

                // Verify Role and Context
                assertThat(systemPromptResult).contains("## 역할: 회의록 데이터 구조화 전문가");
                assertThat(systemPromptResult).contains("## 기준 정보");
                assertThat(systemPromptResult).contains("회의 일시:");

                // Verify JSON Transcript structure
                assertThat(systemPromptResult).contains("## 전사 내용");
                // Check if the JSON contains the segment text and speaker
                assertThat(systemPromptResult).contains("Speaker A");
                assertThat(systemPromptResult).contains("Let's decide on the budget.");
                assertThat(systemPromptResult).contains("Speaker B");
                assertThat(systemPromptResult).contains("Agreed.");

                // Verify Tag Mapping Rules
                assertThat(systemPromptResult).contains("## 태그 매핑 규칙");
                assertThat(systemPromptResult).contains("1. #제목: 회의의 핵심 주제를 반영한 제목을 'title' 키에 할당하십시오.");
                assertThat(systemPromptResult).contains("#일정: 향후 일정 및 후속 실행 과제를 'schedules' 배열로 추출하십시오.");

                // Verify Standard Tags presence
                assertThat(systemPromptResult).contains("#제목");
                assertThat(systemPromptResult).contains("#참석자");
                assertThat(systemPromptResult).contains("#주요요약");
                assertThat(systemPromptResult).contains("#회의내용");
                assertThat(systemPromptResult).contains("#일정");

                assertThat(systemPromptResult).contains("\"speaker\": \"발화자\"");
                assertThat(systemPromptResult).contains("\"assignee\": \"담당자 (없으면 null)\"");
                assertThat(systemPromptResult).contains("\"origin_text\": \"원문 문장\"");

                // Verify Constraints
                assertThat(systemPromptResult).contains("## 제약 사항");

                // userPrompt: Loaded from selected MinutesTemplate.prompt
                assertThat(request.getUserPrompt()).isEqualTo("You are a helpful assistant.");

                assertThat(request.getModelName()).isEqualTo("gemini-pro");
                assertThat(request.getBaseUrl()).isEqualTo("https://generativelanguage.googleapis.com/v1beta/models/");
        }

        @Test
        @DisplayName("Should normalize SPEAKER labels to Korean speaker index plus one")
        void createRequest_NormalizeSpeakerLabelsForPrompt() {
                // Given
                MinutesTemplate template = MinutesTemplate.builder()
                                .name("Speaker Normalize Template")
                                .prompt("Generate minutes")
                                .useTitle(true)
                                .build();

                ObjectMapper mapper = new ObjectMapper();
                ObjectNode configNode = mapper.createObjectNode();
                VendorConfig vendorConfig = VendorConfig.builder()
                                .vendorName("Google")
                                .modelName("gemini-pro")
                                .config(configNode)
                                .isActive(true)
                                .build();

                List<SttSegmentDto> transcript = List.of(
                                SttSegmentDto.builder()
                                                .speaker("SPEAKER_02")
                                                .text("첫 번째 발화")
                                                .start(0.0)
                                                .end(5.0)
                                                .build(),
                                SttSegmentDto.builder()
                                                .speaker("speaker12")
                                                .text("두 번째 발화")
                                                .start(5.0)
                                                .end(10.0)
                                                .build(),
                                SttSegmentDto.builder()
                                                .speaker("speaker000")
                                                .text("세 번째 발화")
                                                .start(10.0)
                                                .end(15.0)
                                                .build());

                LocalDateTime meetingDateTime = LocalDateTime.of(2026, 1, 5, 14, 0);

                // When
                MinutesGenerationRequest request = minutesPromptService.createRequest(
                                template, transcript, vendorConfig, meetingDateTime);

                // Then
                String systemPromptResult = request.getSystemPrompt();
                assertThat(systemPromptResult).contains("\"speaker\":\"화자 3\"");
                assertThat(systemPromptResult).contains("\"speaker\":\"화자 13\"");
                assertThat(systemPromptResult).contains("\"speaker\":\"화자 1\"");
                assertThat(systemPromptResult).doesNotContain("\"speaker\":\"SPEAKER_02\"");
                assertThat(systemPromptResult).doesNotContain("\"speaker\":\"speaker12\"");
                assertThat(systemPromptResult).doesNotContain("\"speaker\":\"speaker000\"");
        }

        @Test
        @DisplayName("Should keep non-target speaker labels unchanged")
        void createRequest_KeepNonTargetSpeakerLabelsUnchanged() {
                // Given
                MinutesTemplate template = MinutesTemplate.builder()
                                .name("Speaker Keep Template")
                                .prompt("Generate minutes")
                                .useTitle(true)
                                .build();

                ObjectMapper mapper = new ObjectMapper();
                ObjectNode configNode = mapper.createObjectNode();
                VendorConfig vendorConfig = VendorConfig.builder()
                                .vendorName("Google")
                                .modelName("gemini-pro")
                                .config(configNode)
                                .isActive(true)
                                .build();

                List<SttSegmentDto> transcript = List.of(
                                SttSegmentDto.builder()
                                                .speaker("김철수")
                                                .text("안녕하세요")
                                                .start(0.0)
                                                .end(3.0)
                                                .build(),
                                SttSegmentDto.builder()
                                                .speaker("Unknown")
                                                .text("확인했습니다")
                                                .start(3.0)
                                                .end(6.0)
                                                .build());

                LocalDateTime meetingDateTime = LocalDateTime.of(2026, 1, 5, 14, 0);

                // When
                MinutesGenerationRequest request = minutesPromptService.createRequest(
                                template, transcript, vendorConfig, meetingDateTime);

                // Then
                String systemPromptResult = request.getSystemPrompt();
                assertThat(systemPromptResult).contains("\"speaker\":\"김철수\"");
                assertThat(systemPromptResult).contains("\"speaker\":\"Unknown\"");
        }
}
