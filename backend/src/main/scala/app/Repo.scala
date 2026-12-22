package app

import cats.syntax.all.*
import doobie.*
import doobie.implicits.*
import io.circe.parser
import io.circe.syntax.*

/** Слой доступа к данным (PostgreSQL через Doobie). */
class Repo:

  // ---------- пользователи ----------
  def findUser(email: String): ConnectionIO[Option[(Long, String)]] =
    sql"select id, password_hash from users where email = $email".query[(Long, String)].option

  def createUser(email: String, hash: String): ConnectionIO[Long] =
    sql"insert into users(email, password_hash) values ($email, $hash)".update.withUniqueGeneratedKeys[Long]("id")

  // ---------- опросы ----------
  private type SurveyRow = (Long, Long, String, String, String, String, Long)

  private val surveySelect =
    fr"""select s.id, s.owner_id, s.slug, s.title, s.description, s.status,
         (select count(*) from responses r where r.survey_id = s.id)
         from surveys s """

  private def questionsOf(sid: Long): ConnectionIO[List[QuestionOut]] =
    sql"select id, kind, body, required, options from questions where survey_id = $sid order by pos"
      .query[(Long, String, String, Boolean, String)]
      .to[List]
      .map(_.map { case (id, k, t, r, o) =>
        QuestionOut(id, k, t, r, parser.decode[List[String]](o).getOrElse(Nil))
      })

  private def hydrate(r: SurveyRow): ConnectionIO[SurveyOut] =
    questionsOf(r._1).map(qs => SurveyOut(r._1, r._2, r._3, r._4, r._5, r._6, r._7, qs))

  def createSurvey(owner: Long, slug: String, in: SurveyIn): ConnectionIO[Long] =
    for
      id <- sql"insert into surveys(owner_id, slug, title, description) values ($owner, $slug, ${in.title}, ${in.description})".update
        .withUniqueGeneratedKeys[Long]("id")
      _ <- in.questions.zipWithIndex.traverse_ { case (q, i) =>
        val opts = q.options.asJson.noSpaces
        sql"""insert into questions(survey_id, pos, kind, body, required, options)
              values ($id, $i, ${q.kind}, ${q.text}, ${q.required}, $opts)""".update.run
      }
    yield id

  def surveysOf(owner: Long): ConnectionIO[List[SurveyOut]] =
    (surveySelect ++ fr"where s.owner_id = $owner order by s.id desc")
      .query[SurveyRow].to[List].flatMap(_.traverse(hydrate))

  def surveyById(id: Long): ConnectionIO[Option[SurveyOut]] =
    (surveySelect ++ fr"where s.id = $id").query[SurveyRow].option.flatMap(_.traverse(hydrate))

  def surveyBySlug(slug: String): ConnectionIO[Option[SurveyOut]] =
    (surveySelect ++ fr"where s.slug = $slug").query[SurveyRow].option.flatMap(_.traverse(hydrate))

  def setStatus(id: Long, status: String): ConnectionIO[Unit] =
    sql"update surveys set status = $status where id = $id".update.run.void

  def deleteSurvey(id: Long): ConnectionIO[Unit] =
    sql"delete from surveys where id = $id".update.run.void

  // ---------- ответы ----------
  def submit(sid: Long, respondent: Option[Long], answers: List[AnswerIn]): ConnectionIO[Unit] =
    for
      rid <- sql"insert into responses(survey_id, respondent_id) values ($sid, $respondent)".update
        .withUniqueGeneratedKeys[Long]("id")
      _ <- answers.traverse_ { a =>
        sql"insert into answers(response_id, question_id, value) values ($rid, ${a.questionId}, ${a.value})".update.run
      }
    yield ()

  // ---------- аналитика ----------
  def analytics(sid: Long): ConnectionIO[Analytics] =
    for
      title <- sql"select title from surveys where id = $sid".query[String].unique
      total <- sql"select count(*) from responses where survey_id = $sid".query[Long].unique
      days <- sql"""select to_char(submitted_at, 'YYYY-MM-DD'), count(*) from responses
                    where survey_id = $sid group by 1 order by 1""".query[(String, Long)].to[List]
      qs    <- questionsOf(sid)
      stats <- qs.traverse(questionStats)
    yield Analytics(title, total, days.map((d, c) => Bucket(d, c)), stats)

  private def questionStats(q: QuestionOut): ConnectionIO[QuestionStats] =
    if q.kind == "text" then
      sql"select value from answers where question_id = ${q.id} order by id desc limit 50"
        .query[String].to[List]
        .map(t => QuestionStats(q.id, q.text, q.kind, t.size.toLong, Nil, None, t))
    else
      sql"select value, count(*) from answers where question_id = ${q.id} group by value"
        .query[(String, Long)].to[List]
        .map { rows =>
          val m      = rows.toMap
          val labels = if q.kind == "scale" then (1 to 5).map(_.toString).toList else q.options
          val total  = rows.map(_._2).sum
          val avg =
            if q.kind == "scale" && total > 0 then
              Some(rows.flatMap((v, c) => v.toIntOption.map(_ * c)).sum.toDouble / total)
            else None
          QuestionStats(q.id, q.text, q.kind, total, labels.map(l => Bucket(l, m.getOrElse(l, 0L))), avg, Nil)
        }

  def exportCsv(sid: Long): ConnectionIO[String] =
    for
      qs <- questionsOf(sid)
      rs <- sql"""select id, to_char(submitted_at, 'YYYY-MM-DD HH24:MI:SS') from responses
                  where survey_id = $sid order by id""".query[(Long, String)].to[List]
      as <- sql"""select a.response_id, a.question_id, a.value from answers a
                  join responses r on r.id = a.response_id
                  where r.survey_id = $sid order by a.id""".query[(Long, Long, String)].to[List]
    yield
      def esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
      val grouped = as.groupMap(a => (a._1, a._2))(_._3)
      val header  = (List("response_id", "submitted_at") ++ qs.map(_.text)).map(esc).mkString(",")
      val lines = rs.map { (id, at) =>
        (List(id.toString, at) ++ qs.map(q => grouped.getOrElse((id, q.id), Nil).mkString("; ")))
          .map(esc).mkString(",")
      }
      "\uFEFF" + (header :: lines).mkString("\r\n")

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
