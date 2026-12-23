import { api } from '../../shared/api'

export interface Session {
  token: string
  email: string
}

export const authApi = {
  login: (email: string, password: string) => api.post<Session>('/api/auth/login', { email, password }),
  register: (email: string, password: string) => api.post<Session>('/api/auth/register', { email, password }),
  changeEmail: (newEmail: string, password: string) => api.put<Session>('/api/account/email', { newEmail, password }),
  changePassword: (oldPassword: string, newPassword: string) =>
    api.put<{ ok: boolean }>('/api/account/password', { oldPassword, newPassword })
}
