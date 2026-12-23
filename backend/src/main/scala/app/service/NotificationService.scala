package app.service

import app.domain.NotificationOut
import app.push.Push
import app.repository.NotificationRepository
import cats.effect.IO
import doobie.Transactor
import doobie.implicits.*

/** Уведомления в приложении и Web Push. */
class NotificationService(repo: NotificationRepository, push: Push, xa: Transactor[IO]):

  def publicKey: String = push.publicKey

  def list(uid: Long): IO[List[NotificationOut]] = repo.notificationsOf(uid).transact(xa)
  def markRead(uid: Long): IO[Unit]              = repo.markRead(uid).transact(xa)

  def subscribe(uid: Long, endpoint: String, p256dh: String, auth: String): IO[Unit] =
    repo.saveSub(uid, endpoint, p256dh, auth).transact(xa)

  def unsubscribe(endpoint: String): IO[Unit] = repo.deleteSub(endpoint).transact(xa)

  /** Владельцу опроса: запись в историю + push. */
  def onNewResponse(ownerId: Long, surveyId: Long, title: String, total: Long): IO[Unit] =
    val msg = s"Новый ответ на опрос «$title» (всего: $total)"
    val url = s"/surveys/$surveyId/analytics"
    repo.addNotification(ownerId, msg, url).transact(xa) *> push.notifyUser(ownerId, "Новый ответ", msg, url)
