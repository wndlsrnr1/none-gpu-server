package meetings.stt.client;

import meetings.stt.service.model.SttResultDto;
import org.springframework.core.io.Resource;

/**
 * Client interface for external STT API access.
 * 
 * <p>
 * This interface defines the contract for STT conversion operations.
 * It serves as a data access layer for external STT APIs, similar to Repository
 * pattern for database access.
 * 
 * <p>
 * Client layer responsibilities:
 * <ul>
 * <li>External API calls to STT services</li>
 * <li>Response transformation to domain DTOs</li>
 * <li>Error handling for external API failures</li>
 * </ul>
 * 
 * <p>
 * This interface is used by the service layer, and implementation classes
 * access external APIs through HTTP clients (e.g., RestTemplate).
 * Implementation classes are automatically injected via Spring's dependency
 * injection.
 */
public interface SttClient {

    /**
     * Converts audio file to text using external STT API.
     * 
     * <p>
     * This method sends the audio file to an external STT service and returns
     * the transcription results including segments and speakers.
     * 
     * <p>
     * Implementation details:
     * <ul>
     * <li>Audio file is sent as multipart/form-data</li>
     * <li>Language parameter is included in the request</li>
     * <li>Response is transformed to SttResultDto</li>
     * </ul>
     * 
     * @param audioFile Audio file resource to convert (must not be null)
     * @param language  Language code for transcription (e.g., "ko", "en") (must not be null)
     * @return SttResultDto containing transcription results
     * @throws meetings.common.exception.ServerException if external API call fails
     */
    SttResultDto convertAudio(Resource audioFile, String language);
}
