package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.PromptConfig;
import meetings.minutes.entity.VendorConfig;
import meetings.stt.service.model.SttSegmentDto;
import meetings.template.entity.MinutesTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for constructing AI prompts for meeting minutes generation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinutesPromptService {

        private static final String DEFAULT_ROLE = "You are a professional meeting minutes writer.";

        /**
         * Constructs a minutes generation request by combining template, system
         * prompts, and transcript data.
         *
         * @param template        The template configuration.
         * @param transcript      The meeting transcript.
         * @param vendorConfig    The AI vendor configuration.
         * @param meetingDateTime The date and time of the meeting.
         * @return A fully constructed {@link MinutesGenerationRequest}.
         */
        public MinutesGenerationRequest createRequest(
                        MinutesTemplate template,
                        List<SttSegmentDto> transcript,
                        VendorConfig vendorConfig,
                        LocalDateTime meetingDateTime) {

                MinutesTemplate promptTemplate = buildPromptTemplateForLinkage(template);

                // systemPrompt: Build via PromptConfig (includes all data)
                String systemPrompt = PromptConfig.builder()
                                .role(DEFAULT_ROLE)
                                .template(promptTemplate)
                                .transcript(transcript)
                                .baseDate(meetingDateTime.toLocalDate())
                                .meetingDateTime(meetingDateTime)
                                .build()
                                .generate();

                String userPrompt = template.getPrompt();

                return MinutesGenerationRequest.builder()
                                .systemPrompt(systemPrompt)
                                .userPrompt(userPrompt)
                                .baseUrl(vendorConfig.getBaseUrl())
                                .modelName(vendorConfig.getModelName())
                                .apiKey(vendorConfig.getApiKey())
                                .projectId(vendorConfig.getProjectId())
                                .settings(vendorConfig.getConfig())
                                .build();
        }

        private MinutesTemplate buildPromptTemplateForLinkage(MinutesTemplate template) {
                return MinutesTemplate.builder()
                                .name(template.getName())
                                .useTitle(template.getUseTitle())
                                .useParticipants(template.getUseParticipants())
                                .useSummary(template.getUseSummary())
                                .useMeetingOverview(template.getUseMeetingOverview())
                                .useMeetingContent(template.getUseMeetingContent())
                                .useDecisions(template.getUseDecisions())
                                .useFutureSchedule(template.getUseFutureSchedule())
                                .useRemarks(template.getUseRemarks())
                                .fieldsSchemaJson(template.getFieldsSchemaJson())
                                .fieldInstructionsJson(template.getFieldInstructionsJson())
                                .build();
        }
}
