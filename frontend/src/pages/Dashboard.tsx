import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { enablePush, pushEnabled } from '../push'
import type { Survey } from '../types'

const statusLabel = { draft: 'Черновик', published: 'Опубликован', closed: 'Закрыт' }

// Базовый адрес для ссылок. По умолчанию — адрес, по которому открыт сайт.
// Чтобы ссылки открывались у других людей, задайте VITE_PUBLIC_URL (см. README).
const PUBLIC_URL = ((import.meta.env.VITE_PUBLIC_URL as string | undefined) || location.origin).replace(/\/$/, '')
const linkOf = (slug: string) => `${PUBLIC_URL}/s/${slug}`

async function copyText(text: string) {
    if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text)
        return
    }
    // запасной способ для http по IP в локальной сети, где clipboard API недоступен
    const ta = document.createElement('textarea')
    ta.value = text
    ta.style.position = 'fixed'
    ta.style.opacity = '0'
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    ta.remove()
}

export default function Dashboard() {
    const [items, setItems] = useState<Survey[] | null>(null)
    const [error, setError] = useState('')
    const [pushOn, setPushOn] = useState(false)
    const [info, setInfo] = useState('')

    const load = useCallback(() => {
        api.get<Survey[]>('/api/surveys').then(setItems).catch((e) => setError(e.message))
    }, [])

    useEffect(() => {
        load()
        pushEnabled().then(setPushOn).catch(() => {})
    }, [load])

    async function act(id: number, action: 'publish' | 'close') {
        await api.post(`/api/surveys/${id}/${action}`)
        load()
    }
    async function remove(id: number) {
        if (!confirm('Удалить опрос вместе со всеми ответами?')) return
        await api.del(`/api/surveys/${id}`)
        load()
    }
    async function copyLink(s: Survey) {
        const url = linkOf(s.slug)
        try {
            await copyText(url)
            setInfo(`Ссылка на опрос скопирована: ${url}`)
        } catch {
            setInfo(`Не удалось скопировать автоматически. Выделите ссылку вручную: ${url}`)
        }
    }
    async function share(s: Survey) {
        try {
            await navigator.share({ title: s.title, text: `Пройдите опрос: ${s.title}`, url: linkOf(s.slug) })
        } catch (e) {
            if ((e as DOMException).name !== 'AbortError') copyLink(s)
        }
    }
    async function turnOnPush() {
        try {
            const msg = await enablePush()
            setInfo(msg)
            setPushOn(await pushEnabled())
        } catch (e) {
            setInfo(e instanceof Error ? e.message : 'Не удалось включить уведомления')
        }
    }

    return (
        <>
            <div className="row between">
                <h1>Мои опросы</h1>
                {!pushOn && <button className="ghost" onClick={turnOnPush}>Включить push-уведомления</button>}
            </div>
            {info && <p className="note">{info}</p>}
            {error && <p className="error">{error}</p>}
            {items && items.length === 0 && (
                <p className="empty">Опросов пока нет. <Link to="/new">Создайте первый</Link> и отправьте ссылку респондентам.</p>
            )}
            <ul className="list">
                {items?.map((s) => (
                    <li key={s.id} className="panel">
                        <div className="row between">
                            <div>
                                <h2>{s.title}</h2>
                                <p className="muted">{statusLabel[s.status]} · ответов: {s.responses} · вопросов: {s.questions.length}</p>
                            </div>
                            <span className={`badge ${s.status}`}>{statusLabel[s.status]}</span>
                        </div>

                        {s.status === 'published' && (
                            <a className="sharelink" href={linkOf(s.slug)} target="_blank" rel="noreferrer" title="Открыть опрос">
                                {linkOf(s.slug)}
                            </a>
                        )}

                        <div className="row gap wrap">
                            {s.status === 'draft' && <button onClick={() => act(s.id, 'publish')}>Опубликовать</button>}
                            {s.status === 'published' && (
                                <>
                                    <button onClick={() => copyLink(s)}>Копировать ссылку</button>
                                    {'share' in navigator && <button className="ghost" onClick={() => share(s)}>Поделиться</button>}
                                    <a className="btn ghost" href={linkOf(s.slug)} target="_blank" rel="noreferrer">Открыть</a>
                                    <button className="ghost" onClick={() => act(s.id, 'close')}>Закрыть</button>
                                </>
                            )}
                            <Link className="btn ghost" to={`/surveys/${s.id}/analytics`}>Аналитика</Link>
                            <button className="danger" onClick={() => remove(s.id)}>Удалить</button>
                        </div>
                    </li>
                ))}
            </ul>
        </>
    )
}