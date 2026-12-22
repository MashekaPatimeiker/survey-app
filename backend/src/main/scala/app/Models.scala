package app

// ---- запросы ----
final case class AuthReq(email: String, password: String)
final case class QuestionIn(kind: String, text: String, required: Boolean, options: List[String])
final case class SurveyIn(title: String, description: String, questions: List[QuestionIn])
final case class AnswerIn(questionId: Long, value: String)
final case class SubmitIn(answers: List[AnswerIn])
final case class Keys(p256dh: String, auth: String)
final case class PushSub(endpoint: String, keys: Keys)
final case class UnsubIn(endpoint: String)

// ---- ответы ----
final case class AuthResp(token: String, email: String)
final case class ErrorMsg(error: String)
final case class OkResp(ok: Boolean)
final case class IdResp(id: Long)
final case class KeyResp(key: String)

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
