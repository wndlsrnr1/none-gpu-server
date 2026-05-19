package meetings.stt.client.weble;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.stt.client.SttAsyncClient;
import meetings.stt.client.weble.model.WebleSttAsyncPollResponse;
import meetings.stt.client.weble.model.WebleSttAsyncResult;
import meetings.stt.client.weble.model.WebleSttAsyncSubmitResponse;
import meetings.stt.client.weble.model.WebleSttResponse;
import meetings.stt.client.weble.model.WebleSttSegment;
import meetings.stt.client.weble.model.WebleSttSpeaker;
import meetings.stt.service.SttProviderService;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitRequestDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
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
 * Weble STT 비동기 API 연동 구현체이다.
 *
 * <p>
 * 호출자/맥락: `SttServiceImpl`이 비동기 STT submit/poll을 수행할 때 `SttAsyncClient` 구현으로 주입되어 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>Weble async submit API 호출 및 응답 파싱</li>
 *   <li>Weble async poll API 호출 및 상태/결과 매핑</li>
 *   <li>외부 상태 문자열을 내부 표준 DTO(`SttAsync*Dto`)로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Resource/JobId -> REST 호출(Weble) -> Weble 응답 모델 -> 내부 DTO
 *
 * <p>
 * 부작용: 외부 네트워크 호출 및 오류 로깅
 *
 * <p>
 * 아주 친절한 설명: 이 클래스는 외부 API 포맷을 내부 포맷으로 번역하는 어댑터다.
 * 외부 응답이 비정상이면 `ServerException`으로 변환해 상위 파이프라인이 실패 처리를 일관되게 하게 만든다.
 */
@Component
@RequiredArgsConstructor
public class WebleSttAsyncClient implements SttAsyncClient {

    private static final Logger logger = LoggerFactory.getLogger(WebleSttAsyncClient.class);
    private static final String PROVIDER_TYPE = "weble-async";

    @Qualifier("sttRestTemplate")
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SttProviderService sttProviderService;

    /**
     * Weble 비동기 STT 작업을 제출한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.submitSessionAudioAsync`에서 오디오 파일 Resource를 받아 호출한다.
     *
     * <p>
     * 데이터 흐름: Resource + 옵션 -> multipart POST -> JSON 파싱 -> 내부 제출 결과 DTO
     *
     * <p>
     * 아주 친절한 설명: 외부 응답에 `job_id`가 없으면 추적이 불가하므로 즉시 서버 예외로 처리한다.
     * 기본 요청값은 `defaultKo()`를 사용해 한국어 회의 기본 설정을 제공한다.
     *
     * @param audioFile STT 처리할 오디오 리소스
     * @param request 비동기 STT 제출 옵션 (null 가능, null이면 기본값 사용)
     * @return 외부 job ID를 포함한 제출 결과
     * @throws ServerException 외부 호출 실패 또는 응답 파싱 실패 시
     */
    @Override
    public SttAsyncSubmitResultDto submitAsyncJob(Resource audioFile, SttAsyncSubmitRequestDto request) {
        return submitAsyncJob(audioFile, request, null);
    }

    @Override
    public SttAsyncSubmitResultDto submitAsyncJob(
            Resource audioFile,
            SttAsyncSubmitRequestDto request,
            String externalSttToken) {
        SttAsyncSubmitRequestDto submitRequest = request != null
                ? request
                : SttAsyncSubmitRequestDto.defaultKo();

        try {
            SttProviderDto providerConfig = sttProviderService.getActiveProvider(PROVIDER_TYPE);
            String submitUrl = buildSubmitUrl(providerConfig, submitRequest);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            setAuthorizationHeader(headers, providerConfig, externalSttToken);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("audio_file", audioFile);
            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    submitUrl,
                    HttpMethod.POST,
                    requestEntity,
                    String.class);

            WebleSttAsyncSubmitResponse submitResponse = objectMapper.readValue(
                    response.getBody(),
                    WebleSttAsyncSubmitResponse.class);

            if (submitResponse.getJobId() == null || submitResponse.getJobId().isBlank()) {
                throw new ServerException(
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "STT async submit failed. Missing job_id in response.");
            }

            return SttAsyncSubmitResultDto.builder()
                    .jobId(submitResponse.getJobId())
                    .status(SttAsyncStatus.fromExternal(submitResponse.getStatus()))
                    .message(submitResponse.getMessage())
                    .timestamp(submitResponse.getTimestamp())
                    .build();

        } catch (RestClientException e) {
            logger.error("Failed to submit STT async job: {}", e.getMessage(), e);
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT async submit failed. External API call error: %s".formatted(e.getMessage()),
                    e);
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to parse STT async submit response: {}", e.getMessage(), e);
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT async submit failed. Response parsing error: %s".formatted(e.getMessage()),
                    e);
        }
    }

    /**
     * Weble 비동기 STT 작업 상태를 조회한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.pollSessionAudioAsync`에서 scheduler polling 주기에 맞춰 호출한다.
     *
     * <p>
     * 데이터 흐름: jobId -> GET /stt/async/{jobId} -> poll 응답 -> 내부 polling 결과 DTO
     *
     * <p>
     * 아주 친절한 설명: 완료 상태면 `result`를 함께 변환하고,
     * 실패 정보는 `error`를 문자열화해 상위 레이어에서 사용자 메시지로 활용할 수 있게 만든다.
     *
     * @param jobId 외부 비동기 작업 ID
     * @return 상태/결과/에러를 포함한 polling 결과 DTO
     * @throws ServerException 외부 호출 실패 또는 응답 파싱 실패 시
     */
    @Override
    public SttAsyncPollResultDto pollAsyncJob(String jobId) {
        return pollAsyncJob(jobId, null);
    }

    @Override
    public SttAsyncPollResultDto pollAsyncJob(String jobId, String externalSttToken) {
        try {
            SttProviderDto providerConfig = sttProviderService.getActiveProvider(PROVIDER_TYPE);
            String pollUrl = buildPollUrl(providerConfig, jobId);

            HttpHeaders headers = new HttpHeaders();
            setAuthorizationHeader(headers, providerConfig, externalSttToken);
            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    pollUrl,
                    HttpMethod.GET,
                    requestEntity,
                    String.class);

            String responseBody = response.getBody();
            logger.info("STT async poll raw response. jobId={}, response={}", jobId, responseBody);

            WebleSttAsyncPollResponse pollResponse = objectMapper.readValue(
                    responseBody,
                    WebleSttAsyncPollResponse.class);

            if (pollResponse.getJobId() == null || pollResponse.getJobId().isBlank()) {
                throw new ServerException(
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        "STT async poll failed. Missing job_id in response.");
            }

            logger.info("STT async poll parsed. jobId={}, status={}, hasResult={}, hasError={}",
                    pollResponse.getJobId(),
                    pollResponse.getStatus(),
                    pollResponse.getResult() != null,
                    pollResponse.getError() != null);

            if (pollResponse.getResult() != null) {
                WebleSttAsyncResult result = pollResponse.getResult();
                logger.info("STT result details. textBlank={}, segmentsSize={}, speakersSize={}",
                        result.getText() == null || result.getText().isBlank(),
                        result.getSegments() != null ? result.getSegments().size() : 0,
                        result.getSpeakers() != null ? result.getSpeakers().size() : 0);
            }

            SttResultDto resultDto = null;
            if (pollResponse.getResult() != null) {
                resultDto = toSttResultDto(pollResponse.getResult());
            }

            String errorMessage = pollResponse.getError() != null
                    ? pollResponse.getError().toString()
                    : null;

            return SttAsyncPollResultDto.builder()
                    .jobId(pollResponse.getJobId())
                    .status(SttAsyncStatus.fromExternal(pollResponse.getStatus()))
                    .message(pollResponse.getMessage())
                    .createdAt(pollResponse.getCreatedAt())
                    .startedAt(pollResponse.getStartedAt())
                    .completedAt(pollResponse.getCompletedAt())
                    .progress(pollResponse.getProgress())
                    .result(resultDto)
                    .error(errorMessage)
                    .build();

        } catch (RestClientException e) {
            logger.error("Failed to poll STT async job. jobId={}", jobId, e);
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT async poll failed. External API call error: %s".formatted(e.getMessage()),
                    e);
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to parse STT async poll response. jobId={}", jobId, e);
            throw new ServerException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "STT async poll failed. Response parsing error: %s".formatted(e.getMessage()),
                    e);
        }
    }

    private String buildSubmitUrl(SttProviderDto providerConfig, SttAsyncSubmitRequestDto request) {
        String providerOrigin = resolveProviderOrigin(providerConfig.getUrl());
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(providerOrigin + "/ai/api/v1/stt/async/file")
                .queryParam("language", request.getLanguage())
                .queryParam("enable_diarization", request.getEnableDiarization())
                .queryParam("enable_summary", request.getEnableSummary())
                .queryParam("model_size", request.getModelSize())
                .queryParam("whisper_backend", request.getWhisperBackend())
                .queryParamIfPresent("min_speakers", java.util.Optional.ofNullable(request.getMinSpeakers()))
                .queryParamIfPresent("max_speakers", java.util.Optional.ofNullable(request.getMaxSpeakers()));

        if (request.getSummaryModel() != null && !request.getSummaryModel().isBlank()) {
            uriBuilder.queryParam("summary_model", request.getSummaryModel());
        }

        URI uri = uriBuilder.build(true).toUri();
        return uri.toString();
    }

    private String buildPollUrl(SttProviderDto providerConfig, String jobId) {
        String providerOrigin = resolveProviderOrigin(providerConfig.getUrl());
        URI uri = UriComponentsBuilder.fromUriString(providerOrigin + "/ai/api/v1/stt/async/{jobId}")
                .buildAndExpand(jobId)
                .toUri();
        return uri.toString();
    }

    private String resolveProviderOrigin(String providerUrl) {
        URI uri = URI.create(providerUrl);
        StringBuilder builder = new StringBuilder();
        builder.append(uri.getScheme()).append("://").append(uri.getHost());
        if (uri.getPort() > 0) {
            builder.append(":").append(uri.getPort());
        }
        return builder.toString();
    }

    private void setAuthorizationHeader(
            HttpHeaders headers,
            SttProviderDto providerConfig,
            String externalSttToken) {
        if (externalSttToken != null && !externalSttToken.isBlank()) {
            headers.setBearerAuth(externalSttToken);
            return;
        }
        if (providerConfig.getSecretKey() != null && !providerConfig.getSecretKey().isBlank()) {
            headers.setBearerAuth(providerConfig.getSecretKey());
        }
    }

    private SttResultDto toSttResultDto(WebleSttResponse webleResponse) {
        List<SttSegmentDto> segments = new ArrayList<>();
        if (webleResponse.getTranscripts() != null && webleResponse.getTranscripts().getSegments() != null) {
            segments = webleResponse.getTranscripts().getSegments().stream()
                    .map(this::toSttSegmentDto)
                    .collect(Collectors.toList());
        }

        List<SttSpeakerDto> speakers = new ArrayList<>();
        if (webleResponse.getTranscripts() != null && webleResponse.getTranscripts().getSpeakers() != null) {
            speakers = webleResponse.getTranscripts().getSpeakers().stream()
                    .map(this::toSttSpeakerDto)
                    .collect(Collectors.toList());
        }

        String fullText = (webleResponse.getTranscripts() != null)
                ? webleResponse.getTranscripts().getText()
                : null;
        String language = (webleResponse.getMetadata() != null)
                ? webleResponse.getMetadata().getLanguage()
                : null;
        Double duration = (webleResponse.getMetadata() != null)
                ? webleResponse.getMetadata().getDuration()
                : null;

        return SttResultDto.builder()
                .fullText(fullText)
                .segments(segments)
                .speakers(speakers)
                .language(language)
                .duration(duration)
                .build();
    }

    private SttResultDto toSttResultDto(WebleSttAsyncResult asyncResult) {
        List<SttSegmentDto> segments = new ArrayList<>();
        if (asyncResult.getSegments() != null) {
            segments = asyncResult.getSegments().stream()
                    .map(this::toSttSegmentDto)
                    .collect(Collectors.toList());
        }

        List<SttSpeakerDto> speakers = new ArrayList<>();
        if (asyncResult.getSpeakers() != null) {
            speakers = asyncResult.getSpeakers().stream()
                    .map(this::toSttSpeakerDto)
                    .collect(Collectors.toList());
        }

        return SttResultDto.builder()
                .fullText(asyncResult.getText())
                .segments(segments)
                .speakers(speakers)
                .language(asyncResult.getLanguage())
                .duration(asyncResult.getDuration())
                .build();
    }

    private SttSegmentDto toSttSegmentDto(WebleSttSegment segment) {
        return SttSegmentDto.builder()
                .id(segment.getId())
                .start(segment.getStart())
                .end(segment.getEnd())
                .text(segment.getText())
                .speaker(segment.getSpeaker())
                .build();
    }

    private SttSpeakerDto toSttSpeakerDto(WebleSttSpeaker speaker) {
        return SttSpeakerDto.builder()
                .speakerId(speaker.getSpeakerId())
                .totalTime(speaker.getTotalTime())
                .segmentCount(speaker.getSegmentCount())
                .wordCount(speaker.getWordCount())
                .build();
    }
}
