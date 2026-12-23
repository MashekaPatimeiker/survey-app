import { useEffect } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import Shell from './Shell'
import { flushQueue } from '../pwa/offlineQueue'
import Login from '../features/auth/LoginPage'
import Dashboard from '../features/surveys/DashboardPage'
import Builder from '../features/surveys/BuilderPage'
import Respond from '../features/surveys/RespondPage'
import AnalyticsPage from '../features/surveys/AnalyticsPage'
import Notifications from '../features/notifications/NotificationsPage'
import Settings from '../features/settings/SettingsPage'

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
        <Route path="/settings" element={<Settings />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
