package meetings.stt.service;

import meetings.stt.entity.SttProvider;
import meetings.stt.repository.SttProviderRepository;
import meetings.stt.service.model.SttProviderDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service interface for handling STT provider configuration-related business logic.
 * 
 * <p>
 * This interface defines the contract for STT provider configuration operations.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Retrieving active provider configuration from database</li>
 * <li>Providing default configuration when database configuration is not available</li>
 * </ul>
 */
public interface SttProviderService {

    /**
     * Gets active provider configuration.
     * 
     * <p>
     * This method retrieves the active provider configuration from the database.
     * If no active configuration is found, returns hardcoded default values.
     * 
     * @param providerType Provider type identifier (e.g., "weble", "google", "azure")
     *                    (must not be null)
     * @return SttProviderDto containing provider configuration
     */
    SttProviderDto getActiveProvider(String providerType);
}
