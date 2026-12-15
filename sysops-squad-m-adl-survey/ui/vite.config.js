import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The production build is copied into the Spring Boot jar (classpath:/static) by Maven.
// `npm run dev` proxies /api to a locally running backend on port 8080.
export default defineConfig({
  plugins: [react()],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
