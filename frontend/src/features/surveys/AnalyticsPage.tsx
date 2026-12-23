import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Bar, BarChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { surveysApi } from './surveysApi'
import { useResolvedTheme } from '../../shared/theme'
import type { Analytics } from '../../shared/types'

const mono = 'JetBrains Mono Variable, monospace'

function palette(light: boolean) {
  return {
    ink: light ? '#161a33' : '#eef0ff',
    accent: light ? '#5b3df5' : '#c6ff3d',
    dotBg: light ? '#ffffff' : '#07070f',
    grid: light ? 'rgba(30,30,90,.10)' : 'rgba(255,255,255,.07)',
    tick: { fill: light ? '#5b6288' : '#8b92b8', fontSize: 12, fontFamily: mono },
    axis: { stroke: light ? 'rgba(30,30,90,.22)' : 'rgba(255,255,255,.12)' },
    tip: {
      contentStyle: {
        background: light ? 'rgba(255,255,255,.96)' : 'rgba(12,12,24,.92)',
        border: `1px solid ${light ? 'rgba(30,30,90,.16)' : 'rgba(255,255,255,.14)'}`,
        borderRadius: 12,
        color: light ? '#161a33' : '#eef0ff',
        fontFamily: mono,
        fontSize: 12
      },
      cursor: { fill: 'rgba(124,92,255,.12)' }
    }
  }
}

const Defs = ({ light }: { light: boolean }) => (
  <defs>
    <linearGradient id="barGrad" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0%" stopColor="#7c5cff" />
      <stop offset="100%" stopColor={light ? '#27b5e1' : '#c6ff3d'} />
    </linearGradient>
    <linearGradient id="lineGrad" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0%" stopColor="#27e1ff" />
      <stop offset="100%" stopColor="#ff4fa3" />
    </linearGradient>
  </defs>
)

export default function AnalyticsPage() {
  const { id } = useParams()
  const [data, setData] = useState<Analytics | null>(null)
  const [error, setError] = useState('')
  const light = useResolvedTheme() === 'light'
  const c = palette(light)

  const load = useCallback(() => {
    surveysApi.analytics(id!).then(setData).catch((e) => setError(e.message))
  }, [id])

  // «живые» результаты: обновляем раз в 5 секунд
  useEffect(() => {
    load()
    const t = setInterval(load, 5000)
    return () => clearInterval(t)
  }, [load])

  async function download() {
    const blob = await surveysApi.exportCsv(id!)
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = `survey-${id}.csv`
    a.click()
    URL.revokeObjectURL(a.href)
  }

  if (error) return <p className="error">{error}</p>
  if (!data) return <p className="muted">Загрузка…</p>

  return (
    <>
      <p><Link to="/">← Все опросы</Link></p>
      <div className="row between">
        <h1>{data.title}</h1>
        <button className="ghost" onClick={download}>Скачать CSV</button>
      </div>
      <div className="panel">
        <span className="eyebrow">total responses</span>
        <p className="big">{data.totalResponses}</p>
        <p className="muted">всего ответов · обновляется в реальном времени <i className="live" /></p>
      </div>

      {data.byDay.length > 0 && (
        <div className="panel">
          <h2>Ответы по дням</h2>
          <ResponsiveContainer width="100%" height={200}>
            <LineChart data={data.byDay}>
              <Defs light={light} />
              <CartesianGrid stroke={c.grid} strokeDasharray="2 6" />
              <XAxis dataKey="label" tick={c.tick} {...c.axis} />
              <YAxis allowDecimals={false} tick={c.tick} {...c.axis} />
              <Tooltip {...c.tip} />
              <Line type="monotone" dataKey="count" name="Ответов" stroke="url(#lineGrad)" strokeWidth={3}
                dot={{ r: 4, fill: c.dotBg, stroke: '#27e1ff', strokeWidth: 2 }} activeDot={{ r: 7, fill: c.accent }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}

      {data.questions.map((q) => (
        <div key={q.questionId} className="panel">
          <h2>{q.text}</h2>
          <p className="muted">
            Ответов: {q.answers}
            {q.average !== null && ` · среднее: ${q.average.toFixed(2)}`}
          </p>
          {q.kind === 'text' ? (
            q.texts.length === 0 ? <p className="muted">Пока нет ответов</p> : (
              <ul className="texts">{q.texts.map((t, i) => <li key={i}>{t}</li>)}</ul>
            )
          ) : (
            <ResponsiveContainer width="100%" height={Math.max(160, q.counts.length * 38)}>
              <BarChart data={q.counts} layout="vertical" margin={{ left: 16 }}>
                <Defs light={light} />
                <CartesianGrid stroke={c.grid} strokeDasharray="2 6" horizontal={false} />
                <XAxis type="number" allowDecimals={false} tick={c.tick} {...c.axis} />
                <YAxis type="category" dataKey="label" width={110} tick={{ ...c.tick, fill: c.ink }} {...c.axis} />
                <Tooltip {...c.tip} />
                <Bar dataKey="count" name="Ответов" fill="url(#barGrad)" radius={[0, 8, 8, 0]} />
              </BarChart>
            </ResponsiveContainer>
          )}
        </div>
      ))}
    </>
  )
}
