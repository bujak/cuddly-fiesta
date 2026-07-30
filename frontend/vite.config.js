import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Backend Spring Boot działa na :8080 - dev server proxuje /api, dzięki czemu
// frontend nie musi znać adresu backendu ani radzić sobie z CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
