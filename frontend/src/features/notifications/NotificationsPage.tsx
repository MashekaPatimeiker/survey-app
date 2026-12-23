import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { notificationsApi } from './notificationsApi'
import type { Notice } from '../../shared/types'

export default function Notifications() {
  const [items, setItems] = useState<Notice[] | null>(null)

  useEffect(() => {
    notificationsApi.list().then((r) => {
      setItems(r)
      if (r.some((n) => !n.isRead)) notificationsApi.markRead().catch(() => {})
    })
  }, [])

  return (
    <>
      <h1>Уведомления</h1>
      {items && items.length === 0 && <p className="empty">Когда кто-то ответит на ваш опрос, это появится здесь.</p>}
      <ul className="list">
        {items?.map((n) => (
          <li key={n.id} className={`panel ${n.isRead ? '' : 'unread'}`}>
            <Link to={n.url}>{n.message}</Link>
            <p className="muted">{n.createdAt}</p>
          </li>
        ))}
      </ul>
    </>
  )
}
