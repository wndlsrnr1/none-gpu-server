package meetings.stt.client.weble.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing the complete response from Weble STT API.
 * 
 * <p>
 * This DTO matches the actual response structure from Weble STT API.
 * It is used within the Weble client layer to parse the external API response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebleSttResponse {

    /**
     * Metadata information.
     */
    private WebleSttMetadata metadata;

    /**
     * Transcripts information.
     */
    private WebleSttTranscripts transcripts;
}
