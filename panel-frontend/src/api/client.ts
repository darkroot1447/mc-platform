import axios from "axios";

// The backend API base URL. In development, Vite proxies /api to
// http://localhost:8000 (see vite.config.ts). In production, Nginx routes
// /api/* to the panel-backend container (see root docker-compose.yml /
// nginx config).
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "/api";

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem("mcplatform_token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export function websocketUrl(path: string): string {
  const base = API_BASE_URL.startsWith("http")
    ? API_BASE_URL
    : `${window.location.origin}${API_BASE_URL}`;
  const wsBase = base.replace(/^http/, "ws");
  return `${wsBase}${path}`;
}
