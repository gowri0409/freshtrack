import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  build: {
    rollupOptions: {
      output: { manualChunks: { charts: ['recharts'], vendor: ['react', 'react-dom', 'react-router-dom', 'axios'] } },
    },
  },
  server: {
    port: 5173,
    proxy: {
      // In development the Spring Boot API runs on :8080
      '/api': 'http://localhost:8080',
    },
  },
});
