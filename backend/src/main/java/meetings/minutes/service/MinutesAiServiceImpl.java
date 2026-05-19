package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.VendorConfig;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Implementation of {@link MinutesAiService}.
 */
@Service
@RequiredArgsConstructor
public class MinutesAiServiceImpl implements MinutesAiService {

    private final Map<String, MinutesClient> clientMap;

    /**
     * {@inheritDoc}
     * <p>
     * Selects the appropriate {@link MinutesClient} implementation based on the
     * vendor name
     * defined in the {@link VendorConfig}.
     */
    @Override
    public MinutesGenerationResponse generate(VendorConfig config, MinutesGenerationRequest request) {
        String vendorName = config.getVendorName();
        String beanName = vendorName.toLowerCase() + "Client";

        MinutesClient client = Optional.ofNullable(clientMap.get(beanName))
                .orElseThrow(() -> new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                        "No AI Client found for vendor: " + vendorName));

        return client.generate(request);
    }
}
