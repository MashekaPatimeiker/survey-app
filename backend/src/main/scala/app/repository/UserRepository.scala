package app.repository

import cats.syntax.all.*
import doobie.*
import doobie.implicits.*

/** Пользователи. */
class UserRepository:

  // ---------- пользователи ----------
  def findUser(email: String): ConnectionIO[Option[(Long, String)]] =
    sql"select id, password_hash from users where email = $email".query[(Long, String)].option

  def createUser(email: String, hash: String): ConnectionIO[Long] =
    sql"insert into users(email, password_hash) values ($email, $hash)".update.withUniqueGeneratedKeys[Long]("id")

  def userById(id: Long): ConnectionIO[Option[(String, String)]] =
    sql"select email, password_hash from users where id = $id".query[(String, String)].option

  def updateEmail(id: Long, email: String): ConnectionIO[Unit] =
    sql"update users set email = $email where id = $id".update.run.void

  def updatePassword(id: Long, hash: String): ConnectionIO[Unit] =
    sql"update users set password_hash = $hash where id = $id".update.run.void
