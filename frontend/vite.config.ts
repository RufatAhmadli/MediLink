import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const gateway = process.env.GATEWAY_URL ?? 'http://localhost:8080'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // During development, API calls go to the gateway started from backend/ (port 8080).
    // To use a deployed gateway instead: GATEWAY_URL=https://<gateway domain> npm run dev
    proxy: {
      '/api': { target: gateway, changeOrigin: true },
      '/fhir': { target: gateway, changeOrigin: true },
    },
  },
})
