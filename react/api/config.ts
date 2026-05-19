import { currentBackendConfig } from '../config/environment';

/**
 * API Configuration
 * 
 * Determines the base URL for API requests based on the environment.
 */
export const API_BASE_URL = currentBackendConfig.apiBaseUrl;
