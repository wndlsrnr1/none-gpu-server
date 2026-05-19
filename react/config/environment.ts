/// <reference types="vite/client" />
export interface BackendConfig {
  apiBaseUrl: string;
  proxyTarget: string;
}

export interface AIConfig {
  baseUrl: string;
  wsBaseUrl: string;
  sttEndpoint: string;
}

const VITE_ENV = (import.meta.env ?? {}) as ImportMetaEnv;

const PUBLIC_BASE_URL = (VITE_ENV.VITE_PUBLIC_BASE_URL as string | undefined) || 'https://example.com';
const PUBLIC_WS_BASE_URL =
  (VITE_ENV.VITE_PUBLIC_WS_BASE_URL as string | undefined) || PUBLIC_BASE_URL.replace(/^http/, 'ws');

const BACKEND_CONFIG: Record<'development' | 'production', BackendConfig> = {
  development: {
    apiBaseUrl: '/api/v1',
    proxyTarget: 'http://localhost:9000',
  },
  production: {
    apiBaseUrl: `${PUBLIC_BASE_URL}/api/v1`,
    proxyTarget: PUBLIC_BASE_URL,
  },
};

export const currentAIConfig: AIConfig = {
  baseUrl: PUBLIC_BASE_URL,
  wsBaseUrl: PUBLIC_WS_BASE_URL,
  sttEndpoint: '/v2/ai/realtimestt',
};

// Get mode safely - works in both Vite config (Node) and browser contexts
function getMode(): 'development' | 'production' {
  // In Vite config or Node context, check process.env
  if (typeof process !== 'undefined' && process.env) {
    const nodeEnv = process.env.NODE_ENV;
    if (nodeEnv === 'production') return 'production';
    if (nodeEnv === 'development') return 'development';
  }

  // In browser/Vite context, use import.meta.env
  if (VITE_ENV.MODE) {
    const viteMode = VITE_ENV.MODE;
    if (viteMode === 'production') return 'production';
    if (viteMode === 'development') return 'development';
  }

  // Default to development
  return 'development';
}

export const currentBackendConfig: BackendConfig = BACKEND_CONFIG[getMode()] || BACKEND_CONFIG.development;
