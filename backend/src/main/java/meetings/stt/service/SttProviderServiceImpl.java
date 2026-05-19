package meetings.stt.service;

import meetings.stt.entity.SttProvider;
import meetings.stt.repository.SttProviderRepository;
import meetings.stt.service.model.SttProviderDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service implementation class for handling STT provider configuration-related
 * business logic.
 * 
 * <p>
 * This class is an implementation of the {@link SttProviderService} interface,
 * implementing business logic such as retrieving active provider configuration
 * from database and providing default values when configuration is not
 * available.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Retrieving active provider configuration from database</li>
 * <li>Providing default configuration when database configuration is not
 * available</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SttProviderServiceImpl implements SttProviderService {

    private static final Logger logger = LoggerFactory.getLogger(SttProviderServiceImpl.class);

    private final SttProviderRepository sttProviderRepository;

    /**
     * Default configuration values (hardcoded fallback).
     * 
     * <p>
     * These values are used when no active provider configuration is found in the
     * database.
     */
    private static final String DEFAULT_SYNC_URL = "https://example.com/ai/api/v1/stt-only/sync/file";
    private static final String DEFAULT_ASYNC_URL = "https://example.com/ai/api/v1/stt/async/file";

    @Override
    public SttProviderDto getActiveProvider(String providerType) {
        // Try to find active provider in database
        Optional<SttProvider> providerOpt = sttProviderRepository
                .findBySttProviderAndIsActiveTrue(providerType);

        if (providerOpt.isPresent()) {
            SttProvider provider = providerOpt.get();
            logger.info("Using database configuration for provider: {}", providerType);
            return SttProviderDto.builder()
                    .url(provider.getUrl())
                    .secretKey(provider.getSecretKey())
                    .build();
        }

        // Use default values when database configuration is not available
        logger.info("No active provider found in database for type: {}. Using default configuration.", providerType);
        
        String defaultUrl = isAsyncProvider(providerType) ? DEFAULT_ASYNC_URL : DEFAULT_SYNC_URL;
        
        return SttProviderDto.builder()
                .url(defaultUrl)
                .secretKey(null)
                .build();
    }
    
    private boolean isAsyncProvider(String providerType) {
        return providerType != null && providerType.endsWith("-async");
    }
}
