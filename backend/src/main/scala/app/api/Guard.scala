package app.api

import app.auth.Auth
import app.domain.AppError
import cats.effect.IO
import org.http4s.*
import org.http4s.headers.Authorization

/** Достаёт пользователя из заголовка Authorization: Bearer <jwt>. */
class Guard(auth: Auth):

  def userId(req: Request[IO]): Option[Long] =
    req.headers
      .get[Authorization]
      .collect { case Authorization(Credentials.Token(AuthScheme.Bearer, t)) => t }
      .flatMap(auth.verify)

  /** Обязательная авторизация: без неё — AppError.Unauthorized (401). */
  def user(req: Request[IO]): IO[Long] =
    IO.fromOption(userId(req))(AppError.Unauthorized("Требуется вход"))
