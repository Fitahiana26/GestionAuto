import { defineConfig } from 'vite'
import type { Plugin } from 'vite'
import react from '@vitejs/plugin-react'

// En-têtes de sécurité communs au serveur de développement et à `vite preview`.
// (X-Frame-Options / frame-ancestors : empêche d'afficher le site dans l'iframe d'un autre site.)
const securityHeaders = {
  'X-Content-Type-Options': 'nosniff',
  'X-Frame-Options': 'SAMEORIGIN',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
}

// CSP de l'application React (pas appliquée en développement : Vite injecte du code inline pour le HMR).
// La page statique /site-voitures 3/ porte sa propre CSP dans une balise <meta>.
const appCsp = [
  "default-src 'self'",
  "script-src 'self'",
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' data: https:",
  "connect-src 'self'",
  "frame-src 'self' blob:",  // blob: = aperçu des contrats et factures PDF
  "frame-ancestors 'self'",
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
].join('; ')

// Applique la CSP de l'application sauf sur la page statique /site-voitures…, qui a la sienne.
const appCspPlugin: Plugin = {
  name: 'app-csp',
  configurePreviewServer(server) {
    server.middlewares.use((req, res, next) => {
      if (!req.url?.startsWith('/site-voitures')) {
        res.setHeader('Content-Security-Policy', appCsp)
      }
      next()
    })
  },
}

export default defineConfig({
  plugins: [react(), appCspPlugin],
  server: {
    headers: securityHeaders,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  preview: {
    headers: securityHeaders,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
