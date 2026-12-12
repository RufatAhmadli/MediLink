import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // During development, API calls go to the gateway started from backend/ (port 8080).
    proxy: {
      '/api': 'http://localhost:8080',
      '/fhir': 'http://localhost:8080',
    },
  },
})
