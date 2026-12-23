package app.push

import app.config.Config
import app.repository.NotificationRepository
import cats.effect.IO
import cats.syntax.all.*
import doobie.Transactor
import doobie.implicits.*
import io.circe.Json
import nl.martijndwars.webpush.{Notification, PushService as WebPush}
import org.bouncycastle.jce.provider.BouncyCastleProvider

import java.security.Security

/** Отправка Web Push (VAPID). Если ключи не заданы — push отключён, остальное работает. */
class Push(cfg: Config, repo: NotificationRepository, xa: Transactor[IO]):
  Security.addProvider(new BouncyCastleProvider())

  private val svc: Option[WebPush] =
    if cfg.vapidPublic.nonEmpty && cfg.vapidPrivate.nonEmpty then
      Some(new WebPush(cfg.vapidPublic, cfg.vapidPrivate, cfg.vapidSubject))
    else None

  def publicKey: String = if svc.isDefined then cfg.vapidPublic else ""

  def notifyUser(userId: Long, title: String, body: String, url: String): IO[Unit] =
    svc match
      case None => IO.unit
      case Some(s) =>
        val payload = Json.obj("title" -> Json.fromString(title), "body" -> Json.fromString(body), "url" -> Json.fromString(url)).noSpaces
        repo.subsOf(userId).transact(xa).flatMap {
          _.traverse_ { (endpoint, p256dh, authKey) =>
            IO.blocking(s.send(new Notification(endpoint, p256dh, authKey, payload)))
              .flatMap { resp =>
                val code = resp.getStatusLine.getStatusCode
                if code == 404 || code == 410 then repo.deleteSub(endpoint).transact(xa) else IO.unit
              }
              .handleErrorWith(e => IO.println(s"push error: ${e.getMessage}"))
          }
        }
