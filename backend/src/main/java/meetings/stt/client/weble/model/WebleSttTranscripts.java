package meetings.stt.client.weble.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO representing transcripts from Weble STT API response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttTranscripts {

    /**
     * Complete transcribed text from the audio.
     */
    private String text;

    /**
     * Number of speakers detected.
     */
    @JsonProperty("num_speakers")
    private Integer numSpeakers;

    /**
     * List of transcription segments.
     */
    @Builder.Default
    private List<WebleSttSegment> segments = new ArrayList<>();

    /**
     * List of speaker information.
     */
    @Builder.Default
    private List<WebleSttSpeaker> speakers = new ArrayList<>();
}
