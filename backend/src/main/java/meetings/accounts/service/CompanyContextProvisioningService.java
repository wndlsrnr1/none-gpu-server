package meetings.accounts.service;

import meetings.accounts.entity.User;

/**
 * Service interface for ensuring that an account has an active company context.
 */
public interface CompanyContextProvisioningService {

    /**
     * Ensures that the user has an active membership-backed company context.
     *
     * @param user User account that needs company-scoped access
     * @return Active company ID for the user
     */
    Long ensureCompanyContext(User user);
}
