import { ApiError } from '../shared/api'
import { surveysApi } from '../features/surveys/surveysApi'
import type { AnswerIn } from '../shared/types'

// Очередь ответов в IndexedDB: если сети нет, ответ сохраняется и уходит на сервер позже.
const DB_NAME = 'survey-offline'
const STORE = 'queue'

interface Item {
  id?: number
  slug: string
  answers: AnswerIn[]
}

function open(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const r = indexedDB.open(DB_NAME, 1)
    r.onupgradeneeded = () => r.result.createObjectStore(STORE, { keyPath: 'id', autoIncrement: true })
    r.onsuccess = () => resolve(r.result)
    r.onerror = () => reject(r.error)
  })
}

function tx<T>(mode: IDBTransactionMode, fn: (s: IDBObjectStore) => IDBRequest<T>): Promise<T> {
  return open().then(
    (db) =>
      new Promise<T>((resolve, reject) => {
        const req = fn(db.transaction(STORE, mode).objectStore(STORE))
        req.onsuccess = () => resolve(req.result)
        req.onerror = () => reject(req.error)
      })
  )
}

export const enqueue = (slug: string, answers: AnswerIn[]) => tx('readwrite', (s) => s.add({ slug, answers } as Item))
export const pending = () => tx<Item[]>('readonly', (s) => s.getAll())

/** Отправляет накопленные ответы. Возвращает число доставленных. */
export async function flushQueue(): Promise<number> {
  let sent = 0
  for (const item of await pending()) {
    try {
      await surveysApi.submit(item.slug, item.answers)
      await tx('readwrite', (s) => s.delete(item.id!))
      sent++
    } catch (e) {
      if (e instanceof ApiError && e.status >= 400 && e.status < 500) {
        await tx('readwrite', (s) => s.delete(item.id!)) // опрос закрыт/удалён — ответ не примут никогда
      } else {
        break // сети всё ещё нет
      }
    }
  }
  return sent
}
