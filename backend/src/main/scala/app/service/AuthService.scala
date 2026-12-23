package app.service

import app.auth.Auth
import app.domain.*
import app.repository.UserRepository
import cats.effect.IO
import doobie.Transactor
import doobie.implicits.*

/** Регистрация, вход и управление аккаунтом. */
class AuthService(users: UserRepository, xa: Transactor[IO], auth: Auth):

  private def norm(email: String) = email.trim.toLowerCase
  private val badCredentials      = AppError.Unauthorized("Неверный email или пароль")

  def register(rawEmail: String, password: String): IO[Session] =
    val email = norm(rawEmail)
    for
      _        <- ensure(email.contains("@") && password.length >= 6, AppError.Invalid("Нужен корректный email и пароль от 6 символов"))
      existing <- users.findUser(email).transact(xa)
      _        <- ensure(existing.isEmpty, AppError.Conflict("Пользователь с таким email уже есть"))
      hash     <- IO.blocking(auth.hash(password))
      id       <- users.createUser(email, hash).transact(xa)
    yield Session(auth.issue(id), email)

  def login(rawEmail: String, password: String): IO[Session] =
    val email = norm(rawEmail)
    for
      row   <- users.findUser(email).transact(xa)
      found <- IO.fromOption(row)(badCredentials)
      ok    <- IO.blocking(auth.check(password, found._2))
      _     <- ensure(ok, badCredentials)
    yield Session(auth.issue(found._1), email)

  private def user(uid: Long): IO[(String, String)] =
    users.userById(uid).transact(xa).flatMap(o => IO.fromOption(o)(AppError.NotFound("Пользователь не найден")))

  def accountEmail(uid: Long): IO[String] = user(uid).map(_._1)

  def changeEmail(uid: Long, newEmail: String, password: String): IO[Session] =
    val email = norm(newEmail)
    for
      _     <- ensure(email.contains("@"), AppError.Invalid("Введите корректный email"))
      u     <- user(uid)
      ok    <- IO.blocking(auth.check(password, u._2))
      _     <- ensure(ok, AppError.Forbidden("Неверный пароль"))
      other <- users.findUser(email).transact(xa)
      _     <- ensure(other.forall(_._1 == uid), AppError.Conflict("Эта почта уже занята"))
      _     <- users.updateEmail(uid, email).transact(xa)
    yield Session(auth.issue(uid), email)

  def changePassword(uid: Long, oldPassword: String, newPassword: String): IO[Unit] =
    for
      _  <- ensure(newPassword.length >= 6, AppError.Invalid("Новый пароль — минимум 6 символов"))
      u  <- user(uid)
      ok <- IO.blocking(auth.check(oldPassword, u._2))
      _  <- ensure(ok, AppError.Forbidden("Неверный текущий пароль"))
      h  <- IO.blocking(auth.hash(newPassword))
      _  <- users.updatePassword(uid, h).transact(xa)
    yield ()
