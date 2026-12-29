import { defineConfig } from 'vite'
import type { Plugin } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// En-têtes de sécurité communs au serveur de développement et à vite preview.
const securityHeaders = {
  'X-Content-Type-Options': 'nosniff',
  'X-Frame-Options': 'SAMEORIGIN',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
}

// CSP de l'application React.
const appCsp = [
  "default-src 'self'",
  "script-src 'self'",
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' data: https:",
  "connect-src 'self'",
  "frame-src 'self' https://www.facebook.com blob:",
  "frame-ancestors 'self'",
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
].join('; ')

// Applique la CSP de l'application.
const appCspPlugin: Plugin = {
  name: 'app-csp',
  configurePreviewServer(server) {
    server.middlewares.use((_req, res, next) => {
      res.setHeader('Content-Security-Policy', appCsp)
      next()
    })
  },
}

// Redirige l'API et les images téléversées vers le backend Spring Boot.
const backendProxy = {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
  },
  '/uploads': {
    target: 'http://localhost:8080',
    changeOrigin: true,
  },
}

export default defineConfig({
  plugins: [react(), tailwindcss(), appCspPlugin],
  optimizeDeps: {
    entries: ['index.html'],
  },
  server: {
    headers: securityHeaders,
    proxy: backendProxy,
  },
  preview: {
    headers: securityHeaders,
    proxy: backendProxy,
  },
})
