package meetings.minutes.service;

import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.VendorConfig;

/**
 * Service interface for AI execution strategies.
 * 
 * <p>
 * Decouples AI vendor selection and execution details from the main
 * orchestration service.
 */
public interface MinutesAiService {

    /**
     * Executes the AI generation call using the provided configuration.
     * 
     * @param config  Vendor configuration to determining which client to use
     * @param request The prepared generation request
     * @return The AI response
     */
    MinutesGenerationResponse generate(VendorConfig config, MinutesGenerationRequest request);
}
