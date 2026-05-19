package meetings.stt.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.stt.service.model.SttSpeakerDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Response DTO for STT conversion endpoint.
 * 
 * <p>
 * This DTO is used to return STT conversion results to the client.
 * It contains the full transcribed text, segments, speakers, language, and duration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttConvertResponse {

    /**
     * Complete transcribed text from the audio.
     */
    private String fullText;

    /**
     * List of transcription segments.
     */
    @Builder.Default
    private List<SttSegmentResponse> segments = new ArrayList<>();

    /**
     * List of speaker information.
     */
    @Builder.Default
    private List<SttSpeakerResponse> speakers = new ArrayList<>();

    /**
     * Detected language code (e.g., "ko", "en").
     */
    private String language;

    /**
     * Audio duration in seconds.
     */
    private Double duration;

    /**
     * Converts SttResultDto to SttConvertResponse.
     * 
     * @param sttResult SttResultDto from service layer (must not be null)
     * @return SttConvertResponse for controller layer
     */
    public static SttConvertResponse of(SttResultDto sttResult) {
        List<SttSegmentResponse> segmentResponses = new ArrayList<>();
        for (SttSegmentDto segmentDto : sttResult.getSegments()) {
            segmentResponses.add(SttSegmentResponse.of(segmentDto));
        }

        List<SttSpeakerResponse> speakerResponses = new ArrayList<>();
        for (SttSpeakerDto speakerDto : sttResult.getSpeakers()) {
            speakerResponses.add(SttSpeakerResponse.of(speakerDto));
        }

        return SttConvertResponse.builder()
                .fullText(sttResult.getFullText())
                .segments(segmentResponses)
                .speakers(speakerResponses)
                .language(sttResult.getLanguage())
                .duration(sttResult.getDuration())
                .build();
    }

    /**
     * Response DTO for a single STT segment.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SttSegmentResponse {
        private Integer id;
        private Double start;
        private Double end;
        private String text;
        private String speaker;

        public static SttSegmentResponse of(SttSegmentDto dto) {
            return SttSegmentResponse.builder()
                    .id(dto.getId())
                    .start(dto.getStart())
                    .end(dto.getEnd())
                    .text(dto.getText())
                    .speaker(dto.getSpeaker())
                    .build();
        }
    }

    /**
     * Response DTO for speaker information.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SttSpeakerResponse {
        private String speakerId;
        private Double totalTime;
        private Integer segmentCount;
        private Integer wordCount;

        public static SttSpeakerResponse of(SttSpeakerDto dto) {
            return SttSpeakerResponse.builder()
                    .speakerId(dto.getSpeakerId())
                    .totalTime(dto.getTotalTime())
                    .segmentCount(dto.getSegmentCount())
                    .wordCount(dto.getWordCount())
                    .build();
        }
    }
}
