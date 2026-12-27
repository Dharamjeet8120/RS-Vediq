import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Backend address for `npm run dev`. Default: Spring Boot on this computer.
// To use the live server instead: BACKEND=https://your-app.onrender.com npm run dev
const BACKEND = process.env.BACKEND || 'http://127.0.0.1:8080';
const proxyTo = { target: BACKEND, changeOrigin: true };

// Website: /, /products, /products/<name>, /blog/<name>, /contact …
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // During development the API calls go to the Spring Boot backend on port 8080
    proxy: { '/api': proxyTo, '/media': proxyTo, '/quote': proxyTo, '/track': proxyTo }
  }
});
