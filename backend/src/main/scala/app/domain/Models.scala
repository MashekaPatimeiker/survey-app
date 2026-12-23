package app.domain

// ---- команды (входные данные бизнес-операций) ----
final case class QuestionIn(kind: String, text: String, required: Boolean, options: List[String])
final case class SurveyIn(title: String, description: String, questions: List[QuestionIn])
final case class AnswerIn(questionId: Long, value: String)

// ---- модели чтения ----
final case class Session(token: String, email: String)

final case class QuestionOut(id: Long, kind: String, text: String, required: Boolean, options: List[String])
final case class SurveyOut(
    id: Long,
    ownerId: Long,
    slug: String,
    title: String,
    description: String,
    status: String,
    responses: Long,
    questions: List[QuestionOut]
)

final case class Bucket(label: String, count: Long)
final case class QuestionStats(
    questionId: Long,
    text: String,
    kind: String,
    answers: Long,
    counts: List[Bucket],
    average: Option[Double],
    texts: List[String]
)
final case class Analytics(title: String, totalResponses: Long, byDay: List[Bucket], questions: List[QuestionStats])
final case class NotificationOut(id: Long, message: String, url: String, isRead: Boolean, createdAt: String)
