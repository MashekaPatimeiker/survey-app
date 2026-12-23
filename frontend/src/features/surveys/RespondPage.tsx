import { useEffect, useState, type FormEvent } from 'react'
import { useParams } from 'react-router-dom'
import { isNetworkError } from '../../shared/api'
import { surveysApi } from './surveysApi'
import { enqueue } from '../../pwa/offlineQueue'
import type { AnswerIn, Survey } from '../../shared/types'

export default function Respond() {
  const { slug = '' } = useParams()
  const [survey, setSurvey] = useState<Survey | null>(null)
  const [error, setError] = useState('')
  const [values, setValues] = useState<Record<number, string[]>>({})
  const [done, setDone] = useState<'sent' | 'queued' | null>(null)
  const [online, setOnline] = useState(navigator.onLine)

  useEffect(() => {
    surveysApi.getPublic(slug).then(setSurvey).catch((e) => setError(e.message))
    const on = () => setOnline(true)
    const off = () => setOnline(false)
    window.addEventListener('online', on)
    window.addEventListener('offline', off)
    return () => {
      window.removeEventListener('online', on)
      window.removeEventListener('offline', off)
    }
  }, [slug])

  const set = (id: number, v: string[]) => setValues((s) => ({ ...s, [id]: v }))
  const toggle = (id: number, opt: string) => {
    const cur = values[id] ?? []
    set(id, cur.includes(opt) ? cur.filter((x) => x !== opt) : [...cur, opt])
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!survey) return
    setError('')
    const missing = survey.questions.filter((q) => q.required && !(values[q.id] ?? []).some((v) => v.trim()))
    if (missing.length) return setError(`Ответьте на обязательные вопросы: ${missing.map((q) => q.text).join(', ')}`)

    const answers: AnswerIn[] = survey.questions.flatMap((q) =>
      (values[q.id] ?? []).filter((v) => v.trim()).map((value) => ({ questionId: q.id, value }))
    )
    try {
      await surveysApi.submit(slug, answers)
      setDone('sent')
    } catch (err) {
      if (isNetworkError(err)) {
        await enqueue(slug, answers)
        setDone('queued')
      } else {
        setError(err instanceof Error ? err.message : 'Ошибка отправки')
      }
    }
  }

  if (error && !survey) return <main className="page narrow"><p className="error">{error}</p></main>
  if (!survey) return <main className="page narrow"><p className="muted">Загрузка…</p></main>

  if (done)
    return (
      <main className="page narrow">
        <div className="panel">
          <h1>Спасибо!</h1>
          <p>{done === 'sent' ? 'Ваш ответ принят.' : 'Сети нет: ответ сохранён на устройстве и уйдёт на сервер, как только связь появится.'}</p>
        </div>
      </main>
    )

  return (
    <main className="page narrow">
      {!online && <p className="note">Вы офлайн. Опрос можно заполнить — ответ отправится позже.</p>}
      <h1>{survey.title}</h1>
      {survey.description && <p className="muted">{survey.description}</p>}
      <form onSubmit={submit}>
        {survey.questions.map((q) => (
          <fieldset key={q.id} className="panel">
            <legend>{q.text}{q.required && <span className="req"> *</span>}</legend>
            {q.kind === 'single' && q.options.map((o) => (
              <label key={o} className="check">
                <input type="radio" name={`q${q.id}`} checked={values[q.id]?.[0] === o} onChange={() => set(q.id, [o])} />{o}
              </label>
            ))}
            {q.kind === 'multiple' && q.options.map((o) => (
              <label key={o} className="check">
                <input type="checkbox" checked={values[q.id]?.includes(o) ?? false} onChange={() => toggle(q.id, o)} />{o}
              </label>
            ))}
            {q.kind === 'scale' && (
              <div className="scale">
                {[1, 2, 3, 4, 5].map((n) => (
                  <label key={n} className={values[q.id]?.[0] === String(n) ? 'on' : ''}>
                    <input type="radio" name={`q${q.id}`} checked={values[q.id]?.[0] === String(n)} onChange={() => set(q.id, [String(n)])} />{n}
                  </label>
                ))}
              </div>
            )}
            {q.kind === 'text' && <textarea rows={3} value={values[q.id]?.[0] ?? ''} onChange={(e) => set(q.id, [e.target.value])} />}
          </fieldset>
        ))}
        {error && <p className="error">{error}</p>}
        <button>Отправить ответ</button>
      </form>
    </main>
  )
}
