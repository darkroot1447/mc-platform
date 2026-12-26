/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  // The backend API base URL is read at request time via
  // process.env.BACKEND_API_URL (see lib/api.ts) — defaults to the
  // panel-backend service name used in the root docker-compose.yml.
  env: {
    BACKEND_API_URL: process.env.BACKEND_API_URL || "http://localhost:8000",
  },
};

module.exports = nextConfig;
