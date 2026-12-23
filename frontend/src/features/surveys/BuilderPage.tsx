import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { surveysApi } from './surveysApi'
import type { Kind, QuestionIn } from '../../shared/types'

const kindLabel: Record<Kind, string> = {
  single: 'Один вариант',
  multiple: 'Несколько вариантов',
  scale: 'Шкала 1–5',
  text: 'Свободный ответ'
}

const blank = (): QuestionIn => ({ kind: 'single', text: '', required: true, options: ['', ''] })

export default function Builder() {
  const nav = useNavigate()
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [questions, setQuestions] = useState<QuestionIn[]>([blank()])
  const [error, setError] = useState('')

  const update = (i: number, patch: Partial<QuestionIn>) =>
    setQuestions((qs) => qs.map((q, j) => (j === i ? { ...q, ...patch } : q)))
  const remove = (i: number) => setQuestions((qs) => qs.filter((_, j) => j !== i))
  const move = (i: number, d: -1 | 1) =>
    setQuestions((qs) => {
      const j = i + d
      if (j < 0 || j >= qs.length) return qs
      const c = [...qs]
      ;[c[i], c[j]] = [c[j], c[i]]
      return c
    })

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError('')
    try {
      await surveysApi.create({ title, description, questions })
      nav('/')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Не удалось сохранить')
    }
  }

  return (
    <form onSubmit={submit}>
      <h1>Новый опрос</h1>
      <div className="panel stack">
        <label>Название<input required value={title} onChange={(e) => setTitle(e.target.value)} /></label>
        <label>Описание<textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} /></label>
      </div>

      {questions.map((q, i) => (
        <div key={i} className="panel stack">
          <div className="row between">
            <strong>Вопрос {i + 1}</strong>
            <div className="row gap">
              <button type="button" className="ghost" onClick={() => move(i, -1)} aria-label="Выше">↑</button>
              <button type="button" className="ghost" onClick={() => move(i, 1)} aria-label="Ниже">↓</button>
              <button type="button" className="danger" onClick={() => remove(i)}>Удалить</button>
            </div>
          </div>
          <label>Текст вопроса<input required value={q.text} onChange={(e) => update(i, { text: e.target.value })} /></label>
          <div className="row gap wrap">
            <label>Тип
              <select value={q.kind} onChange={(e) => update(i, { kind: e.target.value as Kind })}>
                {Object.entries(kindLabel).map(([k, l]) => <option key={k} value={k}>{l}</option>)}
              </select>
            </label>
            <label className="check">
              <input type="checkbox" checked={q.required} onChange={(e) => update(i, { required: e.target.checked })} />
              Обязательный
            </label>
          </div>
          {(q.kind === 'single' || q.kind === 'multiple') && (
            <label>Варианты (каждый с новой строки)
              <textarea
                rows={4}
                value={q.options.join('\n')}
                onChange={(e) => update(i, { options: e.target.value.split('\n') })}
              />
            </label>
          )}
        </div>
      ))}

      {error && <p className="error">{error}</p>}
      <div className="row gap">
        <button type="button" className="ghost" onClick={() => setQuestions([...questions, blank()])}>Добавить вопрос</button>
        <button>Сохранить опрос</button>
      </div>
    </form>
  )
}
