package app.api

import app.service.NotificationService
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl

/** Push-подписки и список уведомлений. */
class NotificationRoutes(svc: NotificationService, guard: Guard) extends Http4sDsl[IO]:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case GET -> Root / "api" / "push" / "key" => Ok(KeyResp(svc.publicKey))

    case req @ POST -> Root / "api" / "push" / "subscribe" =>
      for
        u <- guard.user(req)
        s <- req.as[PushSub]
        _ <- svc.subscribe(u, s.endpoint, s.keys.p256dh, s.keys.auth)
        r <- Ok(OkResp(true))
      yield r

    case req @ POST -> Root / "api" / "push" / "unsubscribe" =>
      for
        _ <- guard.user(req)
        b <- req.as[UnsubIn]
        _ <- svc.unsubscribe(b.endpoint)
        r <- Ok(OkResp(true))
      yield r

    case req @ GET -> Root / "api" / "notifications" =>
      for
        u  <- guard.user(req)
        xs <- svc.list(u)
        r  <- Ok(xs)
      yield r

    case req @ POST -> Root / "api" / "notifications" / "read" =>
      for
        u <- guard.user(req)
        _ <- svc.markRead(u)
        r <- Ok(OkResp(true))
      yield r
  }
