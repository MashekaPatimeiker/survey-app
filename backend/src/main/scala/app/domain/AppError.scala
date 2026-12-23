package app.domain

/** Бизнес-ошибки. Сервисы бросают их, HTTP-слой превращает в коды ответа (см. api/ErrorHandler). */
sealed abstract class AppError(message: String) extends RuntimeException(message)

object AppError:
  final case class Invalid(msg: String)      extends AppError(msg) // 400
  final case class Unauthorized(msg: String) extends AppError(msg) // 401
  final case class Forbidden(msg: String)    extends AppError(msg) // 403
  final case class NotFound(msg: String)     extends AppError(msg) // 404
  final case class Conflict(msg: String)     extends AppError(msg) // 409
  final case class Gone(msg: String)         extends AppError(msg) // 410
