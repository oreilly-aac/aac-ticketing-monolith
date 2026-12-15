import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The production bundle is written straight into the Maven output directory so
// the ui jar serves it from META-INF/resources on the same origin as the API.
export default defineConfig({
  plugins: [react()],
  build: {
    outDir: 'target/classes/META-INF/resources',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/config.js': 'http://localhost:8080',
      '/actuator': 'http://localhost:8080',
    },
  },
})
