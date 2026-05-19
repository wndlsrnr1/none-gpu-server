package meetings.stt.service.model;

import meetings.stt.entity.SessionStt;
import meetings.stt.entity.SttSegment;
import meetings.stt.entity.SttSpeaker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO representing complete STT conversion results.
 * 
 * <p>
 * This DTO is used to transfer STT conversion results between Client and Service layers.
 * It contains the full transcribed text, segments, speakers, language, and duration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttResultDto {

    /**
     * Complete transcribed text from the audio.
     */
    private String fullText;

    /**
     * List of transcription segments.
     */
    @Builder.Default
    private List<SttSegmentDto> segments = new ArrayList<>();

    /**
     * List of speaker information.
     */
    @Builder.Default
    private List<SttSpeakerDto> speakers = new ArrayList<>();

    /**
     * Detected language code (e.g., "ko", "en").
     */
    private String language;

    /**
     * Audio duration in seconds.
     */
    private Double duration;

    /**
     * Creates a SttResultDto from a SessionStt entity.
     * 
     * <p>
     * This method converts a SessionStt entity and its related segments and speakers
     * into a SttResultDto for use in the service layer.
     * 
     * @param sessionStt SessionStt entity to convert (must not be null)
     * @return SttResultDto containing transcription results
     */
    public static SttResultDto of(SessionStt sessionStt) {
        List<SttSegmentDto> segmentDtos = new ArrayList<>();
        for (SttSegment segment : sessionStt.getSegments()) {
            segmentDtos.add(SttSegmentDto.builder()
                    .id(segment.getSegmentId())
                    .start(segment.getStart())
                    .end(segment.getEnd())
                    .text(segment.getText())
                    .speaker(segment.getSpeaker())
                    .build());
        }

        List<SttSpeakerDto> speakerDtos = new ArrayList<>();
        for (SttSpeaker speaker : sessionStt.getSpeakers()) {
            speakerDtos.add(SttSpeakerDto.builder()
                    .speakerId(speaker.getSpeakerId())
                    .totalTime(speaker.getTotalTime())
                    .segmentCount(speaker.getSegmentCount())
                    .wordCount(speaker.getWordCount())
                    .build());
        }

        return SttResultDto.builder()
                .fullText(sessionStt.getFullText())
                .segments(segmentDtos)
                .speakers(speakerDtos)
                .language(sessionStt.getLanguage())
                .duration(sessionStt.getDuration())
                .build();
    }
}
