package app.service

import app.domain.*
import app.repository.SurveyRepository
import cats.effect.IO
import doobie.Transactor
import doobie.implicits.*

/** Бизнес-логика опросов: валидация, права доступа, публичное прохождение. */
class SurveyService(repo: SurveyRepository, notifications: NotificationService, xa: Transactor[IO]):

  private val kinds = Set("single", "multiple", "scale", "text")

  private def validate(in: SurveyIn): Option[String] =
    if in.title.trim.isEmpty then Some("Укажите название опроса")
    else if in.questions.isEmpty then Some("Добавьте хотя бы один вопрос")
    else
      in.questions.collectFirst {
        case q if !kinds(q.kind)      => "Неизвестный тип вопроса"
        case q if q.text.trim.isEmpty => "У каждого вопроса должен быть текст"
        case q if (q.kind == "single" || q.kind == "multiple") && q.options.map(_.trim).count(_.nonEmpty) < 2 =>
          s"Вопрос «${q.text}»: нужно минимум 2 варианта"
      }

  // ---------- владелец ----------
  def list(owner: Long): IO[List[SurveyOut]] = repo.surveysOf(owner).transact(xa)

  def create(owner: Long, in: SurveyIn): IO[Long] =
    val error = validate(in)
    val clean = in.copy(questions = in.questions.map(q => q.copy(options = q.options.map(_.trim).filter(_.nonEmpty))))
    val slug  = java.util.UUID.randomUUID().toString.take(8)
    ensure(error.isEmpty, AppError.Invalid(error.getOrElse(""))) *>
      repo.createSurvey(owner, slug, clean).transact(xa)

  def owned(uid: Long, id: Long): IO[SurveyOut] =
    repo.surveyById(id).transact(xa).flatMap {
      case Some(s) if s.ownerId == uid => IO.pure(s)
      case Some(_)                     => IO.raiseError(AppError.Forbidden("Нет доступа"))
      case None                        => IO.raiseError(AppError.NotFound("Опрос не найден"))
    }

  def setStatus(uid: Long, id: Long, status: String): IO[Unit] = owned(uid, id) *> repo.setStatus(id, status).transact(xa)
  def delete(uid: Long, id: Long): IO[Unit]                    = owned(uid, id) *> repo.deleteSurvey(id).transact(xa)
  def analytics(uid: Long, id: Long): IO[Analytics]            = owned(uid, id) *> repo.analytics(id).transact(xa)
  def exportCsv(uid: Long, id: Long): IO[String]               = owned(uid, id) *> repo.exportCsv(id).transact(xa)

  // ---------- респондент ----------
  def publicSurvey(slug: String): IO[SurveyOut] =
    repo.surveyBySlug(slug).transact(xa).flatMap {
      case Some(s) if s.status == "published" => IO.pure(s.copy(ownerId = 0))
      case Some(s) if s.status == "closed"    => IO.raiseError(AppError.Gone("Опрос закрыт"))
      case _                                  => IO.raiseError(AppError.NotFound("Опрос не найден"))
    }

  def submit(slug: String, respondent: Option[Long], answers: List[AnswerIn]): IO[Unit] =
    repo.surveyBySlug(slug).transact(xa).flatMap {
      case Some(s) if s.status == "published" =>
        val ids      = s.questions.map(_.id).toSet
        val answered = answers.filter(a => a.value.trim.nonEmpty && ids(a.questionId))
        val missing  = s.questions.filter(q => q.required && !answered.exists(_.questionId == q.id))
        for
          _ <- ensure(missing.isEmpty, AppError.Invalid(s"Не заполнены обязательные вопросы: ${missing.map(_.text).mkString(", ")}"))
          _ <- repo.submit(s.id, respondent, answered).transact(xa)
          _ <- notifications
            .onNewResponse(s.ownerId, s.id, s.title, s.responses + 1)
            .handleErrorWith(e => IO.println(s"notify error: ${e.getMessage}"))
            .start // не задерживаем ответ респонденту
        yield ()
      case Some(_) => IO.raiseError(AppError.Gone("Опрос закрыт"))
      case None    => IO.raiseError(AppError.NotFound("Опрос не найден"))
    }
