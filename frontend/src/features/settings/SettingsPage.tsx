import { useState, type FormEvent } from 'react'
import { useAuth } from '../auth/AuthContext'
import { authApi } from '../auth/authApi'
import { getTheme, setTheme, type Theme } from '../../shared/theme'

const themes: { id: Theme; label: string }[] = [
  { id: 'dark', label: 'Тёмная' },
  { id: 'light', label: 'Светлая' },
  { id: 'system', label: 'Как в системе' }
]

type Msg = { ok: boolean; text: string } | null

function Message({ msg }: { msg: Msg }) {
  if (!msg) return null
  return <p className={msg.ok ? 'note' : 'error'}>{msg.text}</p>
}

export default function Settings() {
  const { email, login, logout } = useAuth()
  const [theme, setThemeState] = useState<Theme>(getTheme())

  const [newEmail, setNewEmail] = useState('')
  const [emailPass, setEmailPass] = useState('')
  const [emailMsg, setEmailMsg] = useState<Msg>(null)

  const [oldPass, setOldPass] = useState('')
  const [newPass, setNewPass] = useState('')
  const [repeat, setRepeat] = useState('')
  const [passMsg, setPassMsg] = useState<Msg>(null)

  function pickTheme(t: Theme) {
    setTheme(t)
    setThemeState(t)
  }

  async function changeEmail(e: FormEvent) {
    e.preventDefault()
    setEmailMsg(null)
    try {
      const r = await authApi.changeEmail(newEmail, emailPass)
      login(r.token, r.email)
      setNewEmail('')
      setEmailPass('')
      setEmailMsg({ ok: true, text: `Почта изменена: ${r.email}` })
    } catch (err) {
      setEmailMsg({ ok: false, text: err instanceof Error ? err.message : 'Не удалось изменить почту' })
    }
  }

  async function changePassword(e: FormEvent) {
    e.preventDefault()
    setPassMsg(null)
    if (newPass.length < 6) return setPassMsg({ ok: false, text: 'Новый пароль — минимум 6 символов' })
    if (newPass !== repeat) return setPassMsg({ ok: false, text: 'Пароли не совпадают' })
    if (newPass === oldPass) return setPassMsg({ ok: false, text: 'Новый пароль совпадает с текущим' })
    try {
      await authApi.changePassword(oldPass, newPass)
      setOldPass('')
      setNewPass('')
      setRepeat('')
      setPassMsg({ ok: true, text: 'Пароль изменён' })
    } catch (err) {
      setPassMsg({ ok: false, text: err instanceof Error ? err.message : 'Не удалось изменить пароль' })
    }
  }

  return (
    <>
      <h1>Настройки</h1>

      <section className="panel stack">
        <div>
          <h2>Оформление</h2>
          <p className="muted">Тема сохраняется на этом устройстве.</p>
        </div>
        <div className="seg" role="group" aria-label="Тема оформления">
          {themes.map((t) => (
            <button key={t.id} type="button" className={theme === t.id ? 'on' : ''} aria-pressed={theme === t.id} onClick={() => pickTheme(t.id)}>
              {t.label}
            </button>
          ))}
        </div>
      </section>

      <form className="panel stack" onSubmit={changeEmail}>
        <div>
          <h2>Почта</h2>
          <p className="muted">Сейчас: {email}</p>
        </div>
        <label>Новая почта<input type="email" required autoComplete="email" value={newEmail} onChange={(e) => setNewEmail(e.target.value)} /></label>
        <label>Текущий пароль<input type="password" required autoComplete="current-password" value={emailPass} onChange={(e) => setEmailPass(e.target.value)} /></label>
        <Message msg={emailMsg} />
        <div><button>Изменить почту</button></div>
      </form>

      <form className="panel stack" onSubmit={changePassword}>
        <div>
          <h2>Пароль</h2>
          <p className="muted">Минимум 6 символов.</p>
        </div>
        <label>Текущий пароль<input type="password" required autoComplete="current-password" value={oldPass} onChange={(e) => setOldPass(e.target.value)} /></label>
        <label>Новый пароль<input type="password" required minLength={6} autoComplete="new-password" value={newPass} onChange={(e) => setNewPass(e.target.value)} /></label>
        <label>Повторите новый пароль<input type="password" required minLength={6} autoComplete="new-password" value={repeat} onChange={(e) => setRepeat(e.target.value)} /></label>
        <Message msg={passMsg} />
        <div><button>Изменить пароль</button></div>
      </form>

      <div className="panel row between">
        <div>
          <h2>Аккаунт</h2>
          <p className="muted">Выйти на этом устройстве.</p>
        </div>
        <button className="danger" onClick={logout}>Выйти</button>
      </div>
    </>
  )
}
