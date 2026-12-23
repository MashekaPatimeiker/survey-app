import { api } from '../../shared/api'
import type { Notice } from '../../shared/types'

export const notificationsApi = {
  list: () => api.get<Notice[]>('/api/notifications'),
  markRead: () => api.post<{ ok: boolean }>('/api/notifications/read'),
  pushKey: () => api.get<{ key: string }>('/api/push/key'),
  subscribe: (subscription: PushSubscriptionJSON) => api.post<{ ok: boolean }>('/api/push/subscribe', subscription)
}
