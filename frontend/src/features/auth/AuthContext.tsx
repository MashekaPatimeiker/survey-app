import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { clearSession, getEmail, getToken, saveSession } from '../../shared/api'

interface AuthState {
  token: string | null
  email: string | null
  login: (token: string, email: string) => void
  logout: () => void
}

const Ctx = createContext<AuthState>(null as unknown as AuthState)
export const useAuth = () => useContext(Ctx)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(getToken())
  const [email, setEmail] = useState(getEmail())

  useEffect(() => {
    const onExpired = () => {
      setToken(null)
      setEmail(null)
    }
    window.addEventListener('auth-expired', onExpired)
    return () => window.removeEventListener('auth-expired', onExpired)
  }, [])

  const login = (t: string, e: string) => {
    saveSession(t, e)
    setToken(t)
    setEmail(e)
  }
  const logout = () => {
    clearSession()
    setToken(null)
    setEmail(null)
  }
  return <Ctx.Provider value={{ token, email, login, logout }}>{children}</Ctx.Provider>
}
