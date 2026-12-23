export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message)
  }
}

const TOKEN = 'token'
const EMAIL = 'email'

export const getToken = () => localStorage.getItem(TOKEN)
export const getEmail = () => localStorage.getItem(EMAIL)
export function saveSession(token: string, email: string) {
  localStorage.setItem(TOKEN, token)
  localStorage.setItem(EMAIL, email)
}
export function clearSession() {
  localStorage.removeItem(TOKEN)
  localStorage.removeItem(EMAIL)
}

async function request(method: string, path: string, body?: unknown): Promise<Response> {
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const res = await fetch(path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  })

  if (res.status === 401 && token) {
    clearSession()
    window.dispatchEvent(new Event('auth-expired'))
  }
  if (!res.ok) {
    let msg = res.statusText || `Ошибка ${res.status}`
    try {
      const j = await res.json()
      if (j.error) msg = j.error
    } catch {
      /* тело не JSON */
    }
    throw new ApiError(res.status, msg)
  }
  return res
}

export const api = {
  get: async <T>(path: string) => (await request('GET', path)).json() as Promise<T>,
  post: async <T>(path: string, body?: unknown) => (await request('POST', path, body ?? {})).json() as Promise<T>,
  put: async <T>(path: string, body?: unknown) => (await request('PUT', path, body ?? {})).json() as Promise<T>,
  del: async <T>(path: string) => (await request('DELETE', path)).json() as Promise<T>,
  blob: async (path: string) => (await request('GET', path)).blob()
}

/** Сетевая ошибка (нет соединения), а не ответ сервера. */
export const isNetworkError = (e: unknown) => !(e instanceof ApiError)
