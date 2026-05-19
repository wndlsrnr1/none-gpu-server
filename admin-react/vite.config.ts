import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const proxyTarget = process.env.ADMIN_API_PROXY_TARGET ?? "http://localhost:9000";
const basePath = process.env.VITE_ADMIN_BASE_PATH ?? "/admin/";

export default defineConfig({
  base: basePath,
  plugins: [react()],
  server: {
    headers: {
      "Cache-Control": "no-store, no-cache, must-revalidate, proxy-revalidate",
      Pragma: "no-cache",
      Expires: "0"
    },
    proxy: {
      "/api/v1": {
        target: proxyTarget,
        changeOrigin: true,
        secure: false,
        timeout: 3600000,
        proxyTimeout: 3600000
      }
    }
  }
});
