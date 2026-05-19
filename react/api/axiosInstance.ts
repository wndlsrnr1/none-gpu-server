



import axios from 'axios';
import { API_BASE_URL } from './config';
import { clearAuthData, readAccessToken, readRefreshToken, updateAccessToken } from '../auth/tokenStorage';

/**
 * Axios Instance Configuration
 * baseURL: dynamically determined by environment (proxy or production URL)
 */
const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 0, // Disabled global timeout
  withCredentials: false,
});

let isRedirectingToLogin = false;

// Request Interceptor: Handles authentication headers
axiosInstance.interceptors.request.use(
  (config) => {
    const accessToken = readAccessToken();
    const refreshToken = readRefreshToken();

    // Public endpoints that don't require the Bearer token
    const publicEndpoints = [
      "/auth/login",
      "/registration/signup",
      "/auth/find-id",
      "/auth/find-email",
      "/auth/password/reset"
    ];

    const isPublic = publicEndpoints.some(endpoint => config.url?.includes(endpoint));

    if (!isPublic) {
      // Avoid sending string "undefined" or "null" which causes backend 401
      if (accessToken && accessToken !== 'undefined' && accessToken !== 'null' && accessToken !== '') {
        config.headers.Authorization = `Bearer ${accessToken}`;
      }
      if (refreshToken && refreshToken !== 'undefined' && refreshToken !== 'null' && refreshToken !== '') {
        config.headers["X-Refresh-Token"] = refreshToken;
      }
    }

    // Auto-remove Content-Type for FormData (browser will set correct boundary)
    if (config.data instanceof FormData) {
      delete config.headers["Content-Type"];
    }

    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Standardized error handling and token renewal
axiosInstance.interceptors.response.use(
  (response) => {
    // Save renewed tokens automatically
    const newToken = response.headers["x-new-access-token"];
    if (newToken && typeof newToken === "string") {
      updateAccessToken(newToken);
    }
    return response;
  },
  async (error) => {
    const status = error.response?.status;

    if (status === 401) {
      const currentPath = window.location.pathname;

      // Logout and redirect if unauthorized and NOT already on login/signup pages
      if (typeof window !== 'undefined' &&
        currentPath !== '/login' &&
        currentPath !== '/signup' &&
        currentPath !== '/reset-password' &&
        !currentPath.startsWith('/find-') &&
        !isRedirectingToLogin) {

        isRedirectingToLogin = true;
        clearAuthData("all");
        // Use path-based routing instead of hash
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export default axiosInstance;
