import { useEffect } from 'react'
import { Navigate, NavLink, Outlet, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth'
import { flushQueue } from './offlineQueue'
import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import Builder from './pages/Builder'
import Respond from './pages/Respond'
import AnalyticsPage from './pages/Analytics'
import Notifications from './pages/Notifications'

function Shell() {
  const { token, email, logout } = useAuth()
  if (!token) return <Navigate to="/login" replace />
  return (
    <>
      <header className="bar">
        <strong className="brand"><i className="mark" />Опросы</strong>
        <nav>
          <NavLink to="/" end>Мои опросы</NavLink>
          <NavLink to="/new">Создать</NavLink>
          <NavLink to="/notifications">Уведомления</NavLink>
        </nav>
        <span className="who">{email}</span>
        <button className="ghost" onClick={logout}>Выйти</button>
      </header>
      <main className="page"><Outlet /></main>
    </>
  )
}

export default function App() {
  useEffect(() => {
    flushQueue().catch(() => {})
    const onOnline = () => flushQueue().catch(() => {})
    window.addEventListener('online', onOnline)
    return () => window.removeEventListener('online', onOnline)
  }, [])

  return (
    <Routes>
      <Route path="/s/:slug" element={<Respond />} />
      <Route path="/login" element={<Login />} />
      <Route element={<Shell />}>
        <Route path="/" element={<Dashboard />} />
        <Route path="/new" element={<Builder />} />
        <Route path="/surveys/:id/analytics" element={<AnalyticsPage />} />
        <Route path="/notifications" element={<Notifications />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
