package app.api

import app.service.AuthService
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl

/** POST /api/auth/register, /api/auth/login */
class AuthRoutes(svc: AuthService) extends Http4sDsl[IO]:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case req @ POST -> Root / "api" / "auth" / "register" =>
      for
        b <- req.as[AuthReq]
        s <- svc.register(b.email, b.password)
        r <- Ok(s)
      yield r

    case req @ POST -> Root / "api" / "auth" / "login" =>
      for
        b <- req.as[AuthReq]
        s <- svc.login(b.email, b.password)
        r <- Ok(s)
      yield r
  }
