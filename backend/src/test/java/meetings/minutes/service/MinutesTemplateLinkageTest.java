package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.entity.VendorConfig;
import meetings.stt.service.model.SttSegmentDto;
import meetings.template.entity.MinutesTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class MinutesTemplateLinkageTest {

    @InjectMocks
    private MinutesPromptService minutesPromptService;

    @Test
    @DisplayName("Minutes linkage: meeting-content branch follows useMeetingContent only")
    void createRequest_UseMeetingContentEnabled_ContainsMeetingContentInstructions() {
        // Given
        MinutesTemplate template = baseTemplate();
        template.setUseMeetingOverview(false);
        template.setUseMeetingContent(true);

        MinutesGenerationRequest request = minutesPromptService.createRequest(
                template,
                baseTranscript(),
                baseVendorConfig(),
                LocalDateTime.of(2026, 2, 13, 9, 30));

        // Then
        assertThat(request.getSystemPrompt()).contains("#회의내용");
        assertThat(request.getSystemPrompt()).contains("\"meetingContent\": \"String\"");
    }

    @Test
    @DisplayName("Minutes linkage: changing useMeetingOverview alone does not change meeting-content branch")
    void createRequest_OnlyUseMeetingOverviewEnabled_DoesNotEnableMeetingContentBranch() {
        // Given
        MinutesTemplate baselineTemplate = baseTemplate();
        baselineTemplate.setUseMeetingOverview(false);
        baselineTemplate.setUseMeetingContent(false);

        MinutesTemplate template = baseTemplate();
        template.setUseMeetingOverview(true);
        template.setUseMeetingContent(false);

        MinutesGenerationRequest baselineRequest = minutesPromptService.createRequest(
                baselineTemplate,
                baseTranscript(),
                baseVendorConfig(),
                LocalDateTime.of(2026, 2, 13, 9, 30));

        MinutesGenerationRequest request = minutesPromptService.createRequest(
                template,
                baseTranscript(),
                baseVendorConfig(),
                LocalDateTime.of(2026, 2, 13, 9, 30));

        // Then
        assertThat(request.getSystemPrompt()).doesNotContain("#회의내용");
        assertThat(request.getSystemPrompt()).doesNotContain("\"meetingContent\": \"String\"");
        assertThat(request.getSystemPrompt()).isEqualTo(baselineRequest.getSystemPrompt());
    }

    @Test
    @DisplayName("Minutes linkage: alias off only removes overview section and keeps vendor/stt paths unchanged")
    void createRequest_AliasDisabled_DoesNotChangeVendorAndTranscriptWiring() {
        // Given
        MinutesTemplate template = baseTemplate();
        template.setUseMeetingOverview(false);
        template.setUseMeetingContent(false);

        VendorConfig vendorConfig = baseVendorConfig();
        List<SttSegmentDto> transcript = baseTranscript();
        MinutesGenerationRequest request = minutesPromptService.createRequest(
                template,
                transcript,
                vendorConfig,
                LocalDateTime.of(2026, 2, 13, 9, 30));

        // Then
        assertThat(request.getSystemPrompt()).doesNotContain("#회의내용");
        assertThat(request.getSystemPrompt()).contains("연동 테스트 전사 본문");
        assertThat(request.getModelName()).isEqualTo(vendorConfig.getModelName());
        assertThat(request.getApiKey()).isEqualTo(vendorConfig.getApiKey());
        assertThat(request.getProjectId()).isEqualTo(vendorConfig.getProjectId());
    }

    private MinutesTemplate baseTemplate() {
        return MinutesTemplate.builder()
                .name("Linkage Template")
                .prompt("Minutes prompt linkage test")
                .useTitle(true)
                .useParticipants(true)
                .useSummary(true)
                .useDecisions(true)
                .useFutureSchedule(false)
                .build();
    }

    private List<SttSegmentDto> baseTranscript() {
        SttSegmentDto segment = SttSegmentDto.builder()
                .speaker("Speaker Link")
                .text("연동 테스트 전사 본문")
                .start(0.0)
                .end(4.0)
                .build();
        return List.of(segment);
    }

    private VendorConfig baseVendorConfig() {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode settings = mapper.createObjectNode();
        settings.put("temperature", 0.2);

        return VendorConfig.builder()
                .vendorName("Google")
                .modelName("gemini-2.5-flash")
                .apiKey("dummy-api-key")
                .projectId("dummy-project")
                .config(settings)
                .isActive(true)
                .build();
    }
}
