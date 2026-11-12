import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Where the Spring Boot backend runs. In Docker Compose, set API_PROXY_TARGET=http://backend:8080.
const apiTarget = process.env.API_PROXY_TARGET ?? 'http://localhost:8080'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Read VITE_* variables from the repo-root .env, the same file the backend uses.
  // Vite only exposes VITE_* names to the browser, so DB_PASSWORD/JWT_SECRET never leak.
  envDir: '..',
  server: {
    port: 5173,
    strictPort: true,
    // Docker Compose sets WATCH_POLLING=true: file-change events from a mounted folder
    // don't reach the container, so Vite checks for changes itself to keep hot reload working.
    watch: process.env.WATCH_POLLING === 'true' ? { usePolling: true, interval: 300 } : undefined,
    // The dev server forwards API and image requests to the backend, so the browser
    // sees one origin: no CORS issues, and login cookies just work.
    proxy: {
      '/api': apiTarget,
      '/images': apiTarget,
    },
  },
})
