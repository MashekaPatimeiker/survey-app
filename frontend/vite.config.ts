import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'

const proxy = { '/api': 'http://localhost:8080' }

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      strategies: 'injectManifest', // свой Service Worker: src/sw.ts
      srcDir: 'src/pwa',
      filename: 'sw.ts',
      registerType: 'autoUpdate',
      manifest: {
        name: 'Опросы с аналитикой',
        short_name: 'Опросы',
        description: 'Создавайте опросы, собирайте ответы и смотрите аналитику',
        lang: 'ru',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        background_color: '#08161b',
        theme_color: '#08161b',
        icons: [
          { src: '/icons/icon-192.png', sizes: '192x192', type: 'image/png' },
          { src: '/icons/icon-512.png', sizes: '512x512', type: 'image/png', purpose: 'any maskable' }
        ]
      },
      injectManifest: {
        globPatterns: ['**/*.{js,css,html,png,svg,woff2}'],
        globIgnores: ['**/*vietnamese*', '**/*greek*', '**/*-ext-*']
      }
    })
  ],
  server: { port: 5173, proxy, allowedHosts: true },
  preview: { port: 5173, proxy, allowedHosts: true }
})
