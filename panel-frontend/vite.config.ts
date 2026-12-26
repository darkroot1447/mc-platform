import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// https://vitejs.dev/config/
export default defineConfig({
  base: "/panel/",
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      // Backend API lives on port 8000 (see panel-backend README / root docker-compose.yml)
      "/api": {
        target: "http://localhost:8000",
        changeOrigin: true,
        ws: true,
      },
    },
  },
});
