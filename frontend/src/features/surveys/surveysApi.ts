import { api } from '../../shared/api'
import type { Analytics, AnswerIn, QuestionIn, Survey } from '../../shared/types'

export interface NewSurvey {
  title: string
  description: string
  questions: QuestionIn[]
}

export const surveysApi = {
  // владелец
  list: () => api.get<Survey[]>('/api/surveys'),
  create: (body: NewSurvey) => api.post<{ id: number }>('/api/surveys', body),
  setStatus: (id: number, action: 'publish' | 'close') => api.post<{ ok: boolean }>(`/api/surveys/${id}/${action}`),
  remove: (id: number) => api.del<{ ok: boolean }>(`/api/surveys/${id}`),
  analytics: (id: string | number) => api.get<Analytics>(`/api/surveys/${id}/analytics`),
  exportCsv: (id: string | number) => api.blob(`/api/surveys/${id}/export.csv`),
  // респондент
  getPublic: (slug: string) => api.get<Survey>(`/api/public/surveys/${slug}`),
  submit: (slug: string, answers: AnswerIn[]) => api.post<{ ok: boolean }>(`/api/public/surveys/${slug}/responses`, { answers })
}
