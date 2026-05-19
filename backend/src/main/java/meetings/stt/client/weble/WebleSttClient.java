package meetings.stt.client.weble;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.stt.client.SttClient;
import meetings.stt.client.weble.model.WebleSttResponse;
import meetings.stt.client.weble.model.WebleSttSegment;
import meetings.stt.client.weble.model.WebleSttSpeaker;
import meetings.stt.service.SttProviderService;
import meetings.stt.service.model.SttProviderDto;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.stt.service.model.SttSpeakerDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Client implementation for Weble STT API.
 * 
 * <p>
 * This class implements the {@link SttClient} interface and provides actual
 * implementation of STT conversion using Weble's external API.
 * 
 * <p>
 * Client layer responsibilities:
 * <ul>
 * <li>External API calls to Weble STT service</li>
 * <li>Response transformation from WebleSttResponse to SttResultDto</li>
 * <li>Error handling for external API failures</li>
 * </ul>
 * 
 * <p>
 * This implementation uses RestTemplate to make HTTP requests to the Weble STT
 * API.
 * The API endpoint and parameters are retrieved from database via
 * SttProviderService.
 * If no database configuration is available, default hardcoded values are used.
 * 
 * <p>
 * Response parsing flow:
 * <ol>
 * <li>Parse JSON response to WebleSttResponse (provider-specific model)</li>
 * <li>Convert WebleSttResponse to SttResultDto (common service DTO)</li>
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class WebleSttClient implements SttClient {

    private static final Logger logger = LoggerFactory.getLogger(WebleSttClient.class);

    private static final String PROVIDER_TYPE = "weble";
    private static final String MODEL_SIZE = "large-v3-turbo";
    private static final String WHISPER_BACKEND = "faster-whisper";

    @Qualifier("sttRestTemplate")
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SttProviderService sttProviderService;

    @Override
    public SttResultDto convertAudio(Resource audioFile, String language) {
        try {
            logger.info("Calling Weble STT API for language: {}", language);

            // Get provider configuration from database (or default values)
            SttProviderDto providerConfig = sttProviderService.getActiveProvider(PROVIDER_TYPE);

            // Build request URL with query parameters
            String url = buildRequestUrl(language, providerConfig);

            // Prepare multipart request
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // Add secret key to headers if provided
            if (providerConfig.getSecretKey() != null && !providerConfig.getSecretKey().isEmpty()) {
                headers.set("Authorization", "Bearer " + providerConfig.getSecretKey());
            }

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("audio_file", audioFile);

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // Call external API
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    requestEntity,
                    String.class);

            // Parse response: JSON → WebleSttResponse → SttResultDto
            WebleSttResponse webleResponse = parseWebleResponse(response.getBody());
            return toSttResultDto(webleResponse);

        } catch (RestClientException e) {
            logger.error("Failed to call Weble STT API: {}", e.getMessage(), e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT conversion failed. External API call error: %s".formatted(e.getMessage()), e);
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error during STT conversion: {}", e.getMessage(), e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT conversion failed. Unexpected error: %s".formatted(e.getMessage()), e);
        }
    }

    /**
     * Builds the request URL with query parameters.
     * 
     * <p>
     * For Weble provider, modelSize and whisperBackend are hardcoded as constants.
     * 
     * @param language       Language code for transcription
     * @param providerConfig Provider configuration from database or default values
     * @return Complete request URL with query parameters
     */
    private String buildRequestUrl(String language, SttProviderDto providerConfig) {
        URI uri = UriComponentsBuilder.fromUriString(providerConfig.getUrl())
                .queryParam("language", language)
                .queryParam("enable_diarization", true)
                .queryParam("model_size", MODEL_SIZE)
                .queryParam("whisper_backend", WHISPER_BACKEND)
                .build()
                .toUri();
        return uri.toString();
    }

    /**
     * Parses the JSON response from Weble STT API to WebleSttResponse.
     * 
     * <p>
     * This method parses the provider-specific response structure into
     * WebleSttResponse DTO.
     * 
     * @param responseBody JSON response body from API
     * @return WebleSttResponse containing parsed Weble API response
     * @throws ServerException if response parsing fails or API returned error
     */
    private WebleSttResponse parseWebleResponse(String responseBody) {
        try {
            WebleSttResponse response = objectMapper.readValue(responseBody, WebleSttResponse.class);

            // Check if request was successful
            if (response.getMetadata() == null || response.getMetadata().getSuccess() == null
                    || !response.getMetadata().getSuccess()) {
                String message = (response.getMetadata() != null && response.getMetadata().getMessage() != null)
                        ? response.getMetadata().getMessage()
                        : "STT conversion failed";
                throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                        "STT conversion failed. API returned error: %s".formatted(message));
            }

            logger.info("Successfully parsed Weble STT response. Segments: {}, Speakers: {}",
                    (response.getTranscripts() != null && response.getTranscripts().getSegments() != null)
                            ? response.getTranscripts().getSegments().size()
                            : 0,
                    (response.getTranscripts() != null && response.getTranscripts().getSpeakers() != null)
                            ? response.getTranscripts().getSpeakers().size()
                            : 0);

            return response;

        } catch (JsonProcessingException e) {
            logger.error("Failed to parse Weble STT API response: {}", e.getMessage(), e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT conversion failed. Response parsing error: %s".formatted(e.getMessage()), e);
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error parsing Weble STT response: {}", e.getMessage(), e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT conversion failed. Unexpected parsing error: %s".formatted(e.getMessage()), e);
        }
    }

    /**
     * Converts WebleSttResponse to SttResultDto.
     * 
     * <p>
     * This method transforms provider-specific response structure to
     * common service layer DTO.
     * 
     * @param webleResponse Weble API response
     * @return SttResultDto for service layer
     */
    private SttResultDto toSttResultDto(WebleSttResponse webleResponse) {
        // Convert segments
        List<SttSegmentDto> segments = new ArrayList<>();
        if (webleResponse.getTranscripts() != null && webleResponse.getTranscripts().getSegments() != null) {
            segments = webleResponse.getTranscripts().getSegments().stream()
                    .map(this::toSttSegmentDto)
                    .collect(Collectors.toList());
        }

        // Convert speakers
        List<SttSpeakerDto> speakers = new ArrayList<>();
        if (webleResponse.getTranscripts() != null && webleResponse.getTranscripts().getSpeakers() != null) {
            speakers = webleResponse.getTranscripts().getSpeakers().stream()
                    .map(this::toSttSpeakerDto)
                    .collect(Collectors.toList());
        }

        String fullText = (webleResponse.getTranscripts() != null) ? webleResponse.getTranscripts().getText() : null;
        String detectedLanguage = (webleResponse.getMetadata() != null) ? webleResponse.getMetadata().getLanguage()
                : null;
        Double duration = (webleResponse.getMetadata() != null) ? webleResponse.getMetadata().getDuration() : null;

        return SttResultDto.builder()
                .fullText(fullText)
                .segments(segments)
                .speakers(speakers)
                .language(detectedLanguage)
                .duration(duration)
                .build();
    }

    /**
     * Converts WebleSttSegment to SttSegmentDto.
     * 
     * @param webleSegment Weble segment
     * @return SttSegmentDto
     */
    private SttSegmentDto toSttSegmentDto(WebleSttSegment webleSegment) {
        return SttSegmentDto.builder()
                .id(webleSegment.getId())
                .start(webleSegment.getStart())
                .end(webleSegment.getEnd())
                .text(webleSegment.getText())
                .speaker(webleSegment.getSpeaker())
                .build();
    }

    /**
     * Converts WebleSttSpeaker to SttSpeakerDto.
     * 
     * @param webleSpeaker Weble speaker
     * @return SttSpeakerDto
     */
    private SttSpeakerDto toSttSpeakerDto(WebleSttSpeaker webleSpeaker) {
        return SttSpeakerDto.builder()
                .speakerId(webleSpeaker.getSpeakerId())
                .totalTime(webleSpeaker.getTotalTime())
                .segmentCount(webleSpeaker.getSegmentCount())
                .wordCount(webleSpeaker.getWordCount())
                .build();
    }
}
