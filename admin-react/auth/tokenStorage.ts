import { LoginResponse } from "../types";

const ACCESS_TOKEN_KEY = "admin.accessToken";
const REFRESH_TOKEN_KEY = "admin.refreshToken";
const PROFILE_KEY = "admin.profile";

function isBrowser(): boolean {
  return typeof window !== "undefined";
}

function isValidToken(value: string | null): value is string {
  return value !== null && value !== "" && value !== "undefined" && value !== "null";
}

export function saveAdminTokens(tokens: LoginResponse): void {
  if (!isBrowser()) {
    return;
  }

  window.localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
  window.localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
}

export function readAdminAccessToken(): string | null {
  if (!isBrowser()) {
    return null;
  }

  const token = window.localStorage.getItem(ACCESS_TOKEN_KEY);
  return isValidToken(token) ? token : null;
}

export function readAdminRefreshToken(): string | null {
  if (!isBrowser()) {
    return null;
  }

  const token = window.localStorage.getItem(REFRESH_TOKEN_KEY);
  return isValidToken(token) ? token : null;
}

export function updateAdminAccessToken(accessToken: string): void {
  if (!isBrowser() || !isValidToken(accessToken)) {
    return;
  }

  window.localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
}

export function saveAdminProfile(profile: unknown): void {
  if (!isBrowser()) {
    return;
  }

  window.localStorage.setItem(PROFILE_KEY, JSON.stringify(profile));
}

export function clearAdminSession(): void {
  if (!isBrowser()) {
    return;
  }

  window.localStorage.removeItem(ACCESS_TOKEN_KEY);
  window.localStorage.removeItem(REFRESH_TOKEN_KEY);
  window.localStorage.removeItem(PROFILE_KEY);
}

export function hasAdminSession(): boolean {
  return readAdminAccessToken() !== null && readAdminRefreshToken() !== null;
}
