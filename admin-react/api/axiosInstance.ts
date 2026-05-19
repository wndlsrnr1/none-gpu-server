import axios from "axios";
import { API_BASE_URL } from "./config";
import {
  clearAdminSession,
  readAdminAccessToken,
  readAdminRefreshToken,
  updateAdminAccessToken
} from "../auth/tokenStorage";

const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 0,
  withCredentials: false
});

let isRedirectingToLogin = false;

axiosInstance.interceptors.request.use((config) => {
  const isLoginRequest = config.url?.includes("/auth/login") ?? false;
  const accessToken = readAdminAccessToken();
  const refreshToken = readAdminRefreshToken();

  if (!isLoginRequest && accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }

  if (!isLoginRequest && refreshToken) {
    config.headers["X-Refresh-Token"] = refreshToken;
  }

  return config;
});

axiosInstance.interceptors.response.use(
  (response) => {
    const newAccessToken = response.headers["x-new-access-token"];

    if (typeof newAccessToken === "string") {
      updateAdminAccessToken(newAccessToken);
    }

    return response;
  },
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401 && !isRedirectingToLogin) {
      isRedirectingToLogin = true;
      clearAdminSession();

      if (typeof window !== "undefined" && window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }

    return Promise.reject(error);
  }
);

export default axiosInstance;
