import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// El proxy fa que les crides a /api vagin al backend (port 8080)
// i aixi el navegador veu tot com un sol origen (cookies de sessio sense problemes).
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
