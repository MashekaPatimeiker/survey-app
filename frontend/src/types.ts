export type Kind = 'single' | 'multiple' | 'scale' | 'text'
export type Status = 'draft' | 'published' | 'closed'

export interface Question {
  id: number
  kind: Kind
  text: string
  required: boolean
  options: string[]
}

export interface Survey {
  id: number
  ownerId: number
  slug: string
  title: string
  description: string
  status: Status
  responses: number
  questions: Question[]
}

export interface QuestionIn {
  kind: Kind
  text: string
  required: boolean
  options: string[]
}

export interface Bucket {
  label: string
  count: number
}

export interface QuestionStats {
  questionId: number
  text: string
  kind: Kind
  answers: number
  counts: Bucket[]
  average: number | null
  texts: string[]
}

export interface Analytics {
  title: string
  totalResponses: number
  byDay: Bucket[]
  questions: QuestionStats[]
}

export interface Notice {
  id: number
  message: string
  url: string
  isRead: boolean
  createdAt: string
}

export interface AnswerIn {
  questionId: number
  value: string
}
