package app.api

import app.service.AuthService
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl

/** Настройки аккаунта: /api/account */
class AccountRoutes(svc: AuthService, guard: Guard) extends Http4sDsl[IO]:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case req @ GET -> Root / "api" / "account" =>
      for
        u     <- guard.user(req)
        email <- svc.accountEmail(u)
        r     <- Ok(AccountResp(email))
      yield r

    case req @ PUT -> Root / "api" / "account" / "email" =>
      for
        u <- guard.user(req)
        b <- req.as[ChangeEmailReq]
        s <- svc.changeEmail(u, b.newEmail, b.password)
        r <- Ok(s)
      yield r

    case req @ PUT -> Root / "api" / "account" / "password" =>
      for
        u <- guard.user(req)
        b <- req.as[ChangePasswordReq]
        _ <- svc.changePassword(u, b.oldPassword, b.newPassword)
        r <- Ok(OkResp(true))
      yield r
  }
