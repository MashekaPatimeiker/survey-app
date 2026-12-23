import { notificationsApi } from './notificationsApi'

function urlBase64ToUint8Array(b64: string) {
  const pad = '='.repeat((4 - (b64.length % 4)) % 4)
  const raw = atob((b64 + pad).replace(/-/g, '+').replace(/_/g, '/'))
  return Uint8Array.from(raw, (c) => c.charCodeAt(0))
}

export async function enablePush(): Promise<string> {
  if (!('serviceWorker' in navigator) || !('PushManager' in window) || !('Notification' in window))
    return 'Этот браузер не поддерживает push-уведомления'

  const { key } = await notificationsApi.pushKey()
  if (!key) return 'На сервере не заданы VAPID-ключи (см. README)'

  const perm = await Notification.requestPermission()
  if (perm !== 'granted') return 'Разрешение на уведомления не выдано'

  const reg = await Promise.race([
    navigator.serviceWorker.ready,
    new Promise<never>((_, rej) =>
      setTimeout(() => rej(new Error('Service Worker не активен: запустите npm run build && npm run preview')), 4000)
    )
  ])
  const sub =
    (await reg.pushManager.getSubscription()) ??
    (await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: urlBase64ToUint8Array(key) }))
  await notificationsApi.subscribe(sub.toJSON())
  return 'Уведомления включены'
}

export async function pushEnabled(): Promise<boolean> {
  if (!('serviceWorker' in navigator) || Notification.permission !== 'granted') return false
  const reg = await navigator.serviceWorker.getRegistration()
  return !!(await reg?.pushManager.getSubscription())
}
