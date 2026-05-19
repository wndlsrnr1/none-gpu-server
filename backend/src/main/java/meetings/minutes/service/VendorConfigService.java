package meetings.minutes.service;

import meetings.minutes.entity.VendorConfig;

/**
 * Service interface for VendorConfig domain operations.
 * 
 * <p>
 * This service provides read-only access to VendorConfig for business logic.
 * Admin operations (CRUD) are in AdminVendorConfigService.
 */
public interface VendorConfigService {

    /**
     * Returns the active vendor configuration.
     * 
     * @return Active VendorConfig
     * @throws meetings.common.exception.ResourceNotFoundException if no active
     *                                                             config found
     */
    VendorConfig getActiveConfig();
}
