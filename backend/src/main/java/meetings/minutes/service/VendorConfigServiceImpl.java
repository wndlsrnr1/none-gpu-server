package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.VendorConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link VendorConfigService}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VendorConfigServiceImpl implements VendorConfigService {

    private final VendorConfigRepository vendorConfigRepository;

    @Override
    public VendorConfig getActiveConfig() {
        return vendorConfigRepository.findAllByIsActiveTrue().stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Active vendor config not found"));
    }
}
