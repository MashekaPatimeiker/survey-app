/// <reference lib="webworker" />
import { clientsClaim } from 'workbox-core'
import { precacheAndRoute, cleanupOutdatedCaches, createHandlerBoundToURL } from 'workbox-precaching'
import { registerRoute, NavigationRoute } from 'workbox-routing'
import { NetworkFirst } from 'workbox-strategies'

declare let self: ServiceWorkerGlobalScope & {
    __WB_MANIFEST: Array<string | { url: string; revision: string | null }>
}
self.skipWaiting()
clientsClaim()

// App Shell: все файлы сборки кэшируются при установке
precacheAndRoute(self.__WB_MANIFEST)
cleanupOutdatedCaches()

// SPA-навигация работает без сети
registerRoute(new NavigationRoute(createHandlerBoundToURL('/index.html'), { denylist: [/^\/api\//] }))

// Публичные опросы: сначала сеть, при её отсутствии — последняя копия из кэша
registerRoute(
  ({ url, request }) => request.method === 'GET' && url.pathname.startsWith('/api/public/surveys/'),
  new NetworkFirst({ cacheName: 'public-surveys', networkTimeoutSeconds: 4 })
)

// Web Push
self.addEventListener('push', (event) => {
  let data: { title?: string; body?: string; url?: string } = {}
  try {
    data = event.data?.json() ?? {}
  } catch {
    data = { body: event.data?.text() }
  }
  event.waitUntil(
    self.registration.showNotification(data.title ?? 'Опросы', {
      body: data.body,
      icon: '/icons/icon-192.png',
      badge: '/icons/icon-192.png',
      data: { url: data.url ?? '/' }
    })
  )
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const url: string = event.notification.data?.url ?? '/'
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((list) => {
      for (const c of list) {
        if ('focus' in c) {
          c.navigate(url)
          return c.focus()
        }
      }
      return self.clients.openWindow(url)
    })
  )
})
