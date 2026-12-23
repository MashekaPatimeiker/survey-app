import { useSyncExternalStore } from 'react'

export type Theme = 'dark' | 'light' | 'system'
const KEY = 'theme'
const listeners = new Set<() => void>()

export function getTheme(): Theme {
  const v = localStorage.getItem(KEY)
  return v === 'light' || v === 'dark' || v === 'system' ? v : 'dark'
}

function isDark(t: Theme) {
  return t === 'dark' || (t === 'system' && matchMedia('(prefers-color-scheme: dark)').matches)
}

export function applyTheme(t: Theme) {
  const dark = isDark(t)
  document.documentElement.dataset.theme = dark ? 'dark' : 'light'
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', dark ? '#08161b' : '#f4f1ea')
  listeners.forEach((l) => l())
}

export function setTheme(t: Theme) {
  localStorage.setItem(KEY, t)
  applyTheme(t)
}

export function initTheme() {
  applyTheme(getTheme())
  // режим «как в системе» следует за настройкой ОС
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
    if (getTheme() === 'system') applyTheme('system')
  })
}

const subscribe = (cb: () => void) => {
  listeners.add(cb)
  return () => listeners.delete(cb)
}
const snapshot = (): 'dark' | 'light' => (document.documentElement.dataset.theme === 'light' ? 'light' : 'dark')

/** Текущая применённая тема (для графиков и т.п.). */
export const useResolvedTheme = () => useSyncExternalStore(subscribe, snapshot)
