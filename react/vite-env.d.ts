/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_PUBLIC_BASE_URL?: string;
  readonly VITE_PUBLIC_WS_BASE_URL?: string;
  readonly VITE_STT_WS_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
