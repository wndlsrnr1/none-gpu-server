import { StorageMode } from "../types";

interface AuthTokens {
  accessToken: string;
  refreshToken: string;
}

const STORAGE_MODE_KEY = "auth.storageMode";
const ACCESS_TOKEN_KEY = "accessToken";
const REFRESH_TOKEN_KEY = "refreshToken";
const USER_INFO_KEY = "user_info";

function isBrowser(): boolean {
  return typeof window !== "undefined";
}

function isStorageMode(value: string | null): value is StorageMode {
  return value === "local" || value === "session";
}

function isValidToken(value: string | null): value is string {
  return value !== null && value !== "" && value !== "undefined" && value !== "null";
}

function getStorageByMode(mode: StorageMode): Storage {
  return mode === "local" ? window.localStorage : window.sessionStorage;
}

function getOppositeStorage(mode: StorageMode): Storage {
  return mode === "local" ? window.sessionStorage : window.localStorage;
}

function clearAuthKeys(storage: Storage): void {
  storage.removeItem(ACCESS_TOKEN_KEY);
  storage.removeItem(REFRESH_TOKEN_KEY);
  storage.removeItem(USER_INFO_KEY);
}

function hasValidTokenPair(storage: Storage): boolean {
  const accessToken = storage.getItem(ACCESS_TOKEN_KEY);
  const refreshToken = storage.getItem(REFRESH_TOKEN_KEY);
  return isValidToken(accessToken) && isValidToken(refreshToken);
}

function sanitizeForMode(mode: StorageMode): void {
  const activeStorage = getStorageByMode(mode);
  const oppositeStorage = getOppositeStorage(mode);
  clearAuthKeys(oppositeStorage);

  if (!hasValidTokenPair(activeStorage)) {
    clearAuthKeys(activeStorage);
  }
}

function readStorageModeRaw(): string | null {
  if (!isBrowser()) {
    return null;
  }
  return window.localStorage.getItem(STORAGE_MODE_KEY);
}

export function setStorageMode(mode: StorageMode): void {
  if (!isBrowser()) {
    return;
  }
  window.localStorage.setItem(STORAGE_MODE_KEY, mode);
}

export function getStorageMode(): StorageMode | null {
  const raw = readStorageModeRaw();
  if (!isStorageMode(raw)) {
    return null;
  }
  return raw;
}

export function migrateLegacyAuthState(): void {
  if (!isBrowser()) {
    return;
  }

  const explicitMode = getStorageMode();
  if (explicitMode) {
    sanitizeForMode(explicitMode);
    return;
  }

  const hasLocalPair = hasValidTokenPair(window.localStorage);
  const hasSessionPair = hasValidTokenPair(window.sessionStorage);

  if (hasLocalPair && !hasSessionPair) {
    setStorageMode("local");
    clearAuthKeys(window.sessionStorage);
    return;
  }

  if (!hasLocalPair && hasSessionPair) {
    setStorageMode("session");
    clearAuthKeys(window.localStorage);
    return;
  }

  if (hasLocalPair && hasSessionPair) {
    setStorageMode("session");
    clearAuthKeys(window.localStorage);
    return;
  }

  clearAuthKeys(window.localStorage);
  clearAuthKeys(window.sessionStorage);
  window.localStorage.removeItem(STORAGE_MODE_KEY);
}

function ensureReady(): void {
  migrateLegacyAuthState();
}

function getActiveStorage(): Storage | null {
  if (!isBrowser()) {
    return null;
  }

  ensureReady();
  const mode = getStorageMode();
  if (!mode) {
    return null;
  }

  return getStorageByMode(mode);
}

function getActiveTokenPair(): AuthTokens | null {
  const activeStorage = getActiveStorage();
  if (!activeStorage) {
    return null;
  }

  const accessToken = activeStorage.getItem(ACCESS_TOKEN_KEY);
  const refreshToken = activeStorage.getItem(REFRESH_TOKEN_KEY);

  if (isValidToken(accessToken) && isValidToken(refreshToken)) {
    return { accessToken, refreshToken };
  }

  if (accessToken || refreshToken) {
    clearAuthData("active");
  }

  return null;
}

export function saveAuthTokens(tokens: AuthTokens, mode: StorageMode): void {
  if (!isBrowser()) {
    return;
  }

  setStorageMode(mode);
  const activeStorage = getStorageByMode(mode);
  const oppositeStorage = getOppositeStorage(mode);

  clearAuthKeys(oppositeStorage);
  activeStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
  activeStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
}

export function updateAccessToken(accessToken: string): void {
  const activeStorage = getActiveStorage();
  if (!activeStorage) {
    return;
  }

  const refreshToken = activeStorage.getItem(REFRESH_TOKEN_KEY);
  if (!isValidToken(accessToken) || !isValidToken(refreshToken)) {
    clearAuthData("active");
    return;
  }

  activeStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
}

export function readAccessToken(): string | null {
  const tokenPair = getActiveTokenPair();
  return tokenPair?.accessToken ?? null;
}

export function readRefreshToken(): string | null {
  const tokenPair = getActiveTokenPair();
  return tokenPair?.refreshToken ?? null;
}

export function saveUserInfo(userInfo: unknown): void {
  const activeStorage = getActiveStorage();
  if (!activeStorage) {
    return;
  }

  const mode = getStorageMode();
  if (!mode) {
    return;
  }

  const oppositeStorage = getOppositeStorage(mode);
  activeStorage.setItem(USER_INFO_KEY, JSON.stringify(userInfo));
  oppositeStorage.removeItem(USER_INFO_KEY);
}

export function readUserInfo<T = unknown>(): T | null {
  const activeStorage = getActiveStorage();
  if (!activeStorage) {
    return null;
  }

  const raw = activeStorage.getItem(USER_INFO_KEY);
  if (!raw) {
    return null;
  }

  try {
    return JSON.parse(raw) as T;
  } catch {
    return null;
  }
}

export function hasAuthenticatedSession(): boolean {
  return getActiveTokenPair() !== null;
}

export function clearAuthData(scope: "active" | "all" = "all"): void {
  if (!isBrowser()) {
    return;
  }

  if (scope === "active") {
    const activeStorage = getActiveStorage();
    if (activeStorage) {
      clearAuthKeys(activeStorage);
    }
    return;
  }

  clearAuthKeys(window.localStorage);
  clearAuthKeys(window.sessionStorage);
  window.localStorage.removeItem(STORAGE_MODE_KEY);
}
