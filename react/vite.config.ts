import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
// import { VitePWA } from 'vite-plugin-pwa'; // [PWA-DISABLED] Service Worker 비활성화됨
import path from 'path';

// https://vitejs.dev/config/
export default defineConfig(({ mode }) => {
  // Load env file based on `mode` in the current working directory.
  // Fix: process.cwd() might error on type check, using '.' which is equivalent for loadEnv
  const env = loadEnv(mode, '.', '');
  const proxyTarget = env.VITE_DEV_PROXY_TARGET || 'http://localhost:9000';

  return {
    plugins: [
      react(),
      // [PWA-DISABLED] Service Worker 비활성화됨 - 캐싱 문제 해결을 위해 임시 비활성화
      // 복구하려면 아래 VitePWA 플러그인 주석을 해제하세요
      // VitePWA({
      //   registerType: 'autoUpdate',
      //   includeAssets: ['logo.svg', 'index.css'],
      //   manifest: {
      //     name: 'Core Meet - AI Meeting Note',
      //     short_name: 'Core Meet',
      //     description: '실시간 받아쓰기와 AI 요약을 특징으로 하는 지능형 회의 기록 앱',
      //     theme_color: '#F2F2F7',
      //     background_color: '#F2F2F7',
      //     display: 'standalone',
      //     orientation: 'portrait',
      //     start_url: '/',
      //     icons: [
      //       {
      //         src: 'logo.svg',
      //         sizes: '192x192 512x512',
      //         type: 'image/svg+xml',
      //         purpose: 'any maskable'
      //       }
      //     ]
      //   }
      // })
    ],
    resolve: {
      alias: {
        // Fix: __dirname is not available in ESM context, using path.resolve with relative path
        '@': path.resolve('./'),
      },
    },
    server: {
      // [DEV-CACHE] 개발 중 캐시 비활성화 - 항상 최신 파일 로드
      headers: {
        'Cache-Control': 'no-store, no-cache, must-revalidate, proxy-revalidate',
        'Pragma': 'no-cache',
        'Expires': '0',
      },
      proxy: {
        '/api/v1': {
          target: proxyTarget,
          changeOrigin: true,
          secure: false,
          timeout: 3600000,      // 1 hour
          proxyTimeout: 3600000, // 1 hour
        },
        '/media': {
          target: proxyTarget,
          changeOrigin: true,
          secure: false,
          timeout: 30000,        // 30 seconds for media files
        },
        '/ws': {
          target: proxyTarget,
          changeOrigin: true,
          secure: false,
          ws: true,
          timeout: 3600000,
        },
      },
    },
    define: {
      // Polyfill process.env.API_KEY for local development
      'process.env.API_KEY': JSON.stringify(env.GEMINI_API_KEY),
    }
  };
});
