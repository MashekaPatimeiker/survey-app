package app.repository

import app.domain.NotificationOut
import cats.syntax.all.*
import doobie.*
import doobie.implicits.*

/** Push-подписки и уведомления. */
class NotificationRepository:

  // ---------- push-подписки и уведомления ----------
  def saveSub(uid: Long, endpoint: String, p256dh: String, auth: String): ConnectionIO[Unit] =
    sql"""insert into push_subscriptions(user_id, endpoint, p256dh, auth)
          values ($uid, $endpoint, $p256dh, $auth)
          on conflict (endpoint) do update
            set user_id = excluded.user_id, p256dh = excluded.p256dh, auth = excluded.auth""".update.run.void

  def deleteSub(endpoint: String): ConnectionIO[Unit] =
    sql"delete from push_subscriptions where endpoint = $endpoint".update.run.void

  def subsOf(uid: Long): ConnectionIO[List[(String, String, String)]] =
    sql"select endpoint, p256dh, auth from push_subscriptions where user_id = $uid"
      .query[(String, String, String)].to[List]

  def addNotification(uid: Long, message: String, url: String): ConnectionIO[Unit] =
    sql"insert into notifications(user_id, message, url) values ($uid, $message, $url)".update.run.void

  def notificationsOf(uid: Long): ConnectionIO[List[NotificationOut]] =
    sql"""select id, message, url, is_read, to_char(created_at, 'YYYY-MM-DD HH24:MI') from notifications
          where user_id = $uid order by id desc limit 50"""
      .query[(Long, String, String, Boolean, String)].to[List]
      .map(_.map((id, m, u, r, c) => NotificationOut(id, m, u, r, c)))

  def markRead(uid: Long): ConnectionIO[Unit] =
    sql"update notifications set is_read = true where user_id = $uid".update.run.void
