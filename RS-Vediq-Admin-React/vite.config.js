import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Backend address for `npm run dev`. Default: Spring Boot on this computer.
// To use the live server instead: BACKEND=https://your-app.onrender.com npm run dev
const BACKEND = process.env.BACKEND || 'http://127.0.0.1:8080';
const proxyTo = { target: BACKEND, changeOrigin: true };

/**
 * Admin panel lives under /admin (/admin/dashboard, /admin/enquiries …),
 * so its files are built for the /admin/ base address.
 */
const historyFallback = () => ({
  name: 'admin-history-fallback',
  configureServer(server) {
    server.middlewares.use((req, _res, next) => {
      const url = req.url || '';
      if (url === '/' ) req.url = '/admin/';
      else if (/^\/admin\/[\w-]+(\/[\w-]+)?(\?.*)?$/.test(url)) req.url = '/admin/';
      next();
    });
  }
});

export default defineConfig({
  base: '/admin/',
  plugins: [react(), historyFallback()],
  server: {
    port: 5174,
    open: '/admin/',
    proxy: { '/api': proxyTo, '/media': proxyTo, '/quote': proxyTo, '/track': proxyTo }
  }
});
