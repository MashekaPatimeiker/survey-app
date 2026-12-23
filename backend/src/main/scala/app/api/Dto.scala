package app.api

import app.domain.AnswerIn

// ---- тела HTTP-запросов ----
final case class AuthReq(email: String, password: String)
final case class SubmitIn(answers: List[AnswerIn])
final case class Keys(p256dh: String, auth: String)
final case class PushSub(endpoint: String, keys: Keys)
final case class UnsubIn(endpoint: String)
final case class ChangeEmailReq(newEmail: String, password: String)
final case class ChangePasswordReq(oldPassword: String, newPassword: String)

// ---- тела HTTP-ответов ----
final case class ErrorMsg(error: String)
final case class OkResp(ok: Boolean)
final case class IdResp(id: Long)
final case class KeyResp(key: String)
final case class AccountResp(email: String)
