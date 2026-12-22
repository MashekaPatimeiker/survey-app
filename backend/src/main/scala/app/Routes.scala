package app

import cats.effect.*
import cats.syntax.all.*
import doobie.Transactor
import doobie.implicits.*
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl
import org.http4s.headers.{`Content-Disposition`, `Content-Type`, Authorization}
import org.typelevel.ci.CIString

class Routes(repo: Repo, xa: Transactor[IO], auth: Auth, push: Push) extends Http4sDsl[IO]:

  private val kinds = Set("single", "multiple", "scale", "text")

  private def userId(req: Request[IO]): Option[Long] =
    req.headers
      .get[Authorization]
      .collect { case Authorization(Credentials.Token(AuthScheme.Bearer, t)) => t }
      .flatMap(auth.verify)

  private def secured(req: Request[IO])(f: Long => IO[Response[IO]]): IO[Response[IO]] =
    userId(req) match
      case Some(u) => f(u)
      case None    => IO.pure(Response[IO](Status.Unauthorized).withEntity(ErrorMsg("Требуется вход")))

  private def owned(req: Request[IO], id: Long)(f: SurveyOut => IO[Response[IO]]): IO[Response[IO]] =
    secured(req) { u =>
      repo.surveyById(id).transact(xa).flatMap {
        case Some(s) if s.ownerId == u => f(s)
        case Some(_)                   => Forbidden(ErrorMsg("Нет доступа"))
        case None                      => NotFound(ErrorMsg("Опрос не найден"))
      }
    }

  private def validate(in: SurveyIn): Option[String] =
    if in.title.trim.isEmpty then Some("Укажите название опроса")
    else if in.questions.isEmpty then Some("Добавьте хотя бы один вопрос")
    else
      in.questions.collectFirst {
        case q if !kinds(q.kind)                  => "Неизвестный тип вопроса"
        case q if q.text.trim.isEmpty             => "У каждого вопроса должен быть текст"
        case q if (q.kind == "single" || q.kind == "multiple") && q.options.map(_.trim).filter(_.nonEmpty).size < 2 =>
          s"Вопрос «${q.text}»: нужно минимум 2 варианта"
      }

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case GET -> Root / "api" / "health" => Ok(OkResp(true))

    // ---------- авторизация ----------
    case req @ POST -> Root / "api" / "auth" / "register" =>
      req.as[AuthReq].flatMap { b =>
        val email = b.email.trim.toLowerCase
        if !email.contains("@") || b.password.length < 6 then
          BadRequest(ErrorMsg("Нужен корректный email и пароль от 6 символов"))
        else
          repo.findUser(email).transact(xa).flatMap {
            case Some(_) => Conflict(ErrorMsg("Пользователь с таким email уже есть"))
            case None =>
              IO.blocking(auth.hash(b.password)).flatMap { h =>
                repo.createUser(email, h).transact(xa).flatMap(id => Ok(AuthResp(auth.issue(id), email)))
              }
          }
      }

    case req @ POST -> Root / "api" / "auth" / "login" =>
      req.as[AuthReq].flatMap { b =>
        val email = b.email.trim.toLowerCase
        repo.findUser(email).transact(xa).flatMap {
          case Some((id, h)) =>
            IO.blocking(auth.check(b.password, h)).flatMap {
              case true  => Ok(AuthResp(auth.issue(id), email))
              case false => IO.pure(Response[IO](Status.Unauthorized).withEntity(ErrorMsg("Неверный email или пароль")))
            }
          case None => IO.pure(Response[IO](Status.Unauthorized).withEntity(ErrorMsg("Неверный email или пароль")))
        }
      }

    // ---------- опросы владельца ----------
    case req @ GET -> Root / "api" / "surveys" =>
      secured(req)(u => repo.surveysOf(u).transact(xa).flatMap(Ok(_)))

    case req @ POST -> Root / "api" / "surveys" =>
      secured(req) { u =>
        req.as[SurveyIn].flatMap { in =>
          validate(in) match
            case Some(err) => BadRequest(ErrorMsg(err))
            case None =>
              val clean = in.copy(questions = in.questions.map(q => q.copy(options = q.options.map(_.trim).filter(_.nonEmpty))))
              val slug  = java.util.UUID.randomUUID().toString.take(8)
              repo.createSurvey(u, slug, clean).transact(xa).flatMap(id => Created(IdResp(id)))
        }
      }

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) =>
      owned(req, id)(s => Ok(s))

    case req @ DELETE -> Root / "api" / "surveys" / LongVar(id) =>
      owned(req, id)(_ => repo.deleteSurvey(id).transact(xa) *> Ok(OkResp(true)))

    case req @ POST -> Root / "api" / "surveys" / LongVar(id) / "publish" =>
      owned(req, id)(_ => repo.setStatus(id, "published").transact(xa) *> Ok(OkResp(true)))

    case req @ POST -> Root / "api" / "surveys" / LongVar(id) / "close" =>
      owned(req, id)(_ => repo.setStatus(id, "closed").transact(xa) *> Ok(OkResp(true)))

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) / "analytics" =>
      owned(req, id)(_ => repo.analytics(id).transact(xa).flatMap(Ok(_)))

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) / "export.csv" =>
      owned(req, id) { _ =>
        repo.exportCsv(id).transact(xa).flatMap { csv =>
          Ok(csv).map(
            _.putHeaders(
              `Content-Type`(MediaType.text.csv, Charset.`UTF-8`),
              `Content-Disposition`("attachment", Map(CIString("filename") -> s"survey-$id.csv"))
            )
          )
        }
      }

    // ---------- публичное прохождение ----------
    case GET -> Root / "api" / "public" / "surveys" / slug =>
      repo.surveyBySlug(slug).transact(xa).flatMap {
        case Some(s) if s.status == "published" => Ok(s.copy(ownerId = 0))
        case Some(s) if s.status == "closed"    => Gone(ErrorMsg("Опрос закрыт"))
        case _                                  => NotFound(ErrorMsg("Опрос не найден"))
      }

    case req @ POST -> Root / "api" / "public" / "surveys" / slug / "responses" =>
      req.as[SubmitIn].flatMap { in =>
        repo.surveyBySlug(slug).transact(xa).flatMap {
          case Some(s) if s.status == "published" =>
            val ids      = s.questions.map(_.id).toSet
            val answered = in.answers.filter(a => a.value.trim.nonEmpty && ids(a.questionId))
            val missing  = s.questions.filter(q => q.required && !answered.exists(_.questionId == q.id))
            if missing.nonEmpty then
              BadRequest(ErrorMsg(s"Не заполнены обязательные вопросы: ${missing.map(_.text).mkString(", ")}"))
            else
              val msg = s"Новый ответ на опрос «${s.title}» (всего: ${s.responses + 1})"
              val url = s"/surveys/${s.id}/analytics"
              for
                _ <- repo.submit(s.id, userId(req), answered).transact(xa)
                _ <- (repo.addNotification(s.ownerId, msg, url).transact(xa) *>
                        push.notifyUser(s.ownerId, "Новый ответ", msg, url)).handleErrorWith(e => IO.println(e.getMessage)).start
                r <- Ok(OkResp(true))
              yield r
          case Some(_) => Gone(ErrorMsg("Опрос закрыт"))
          case None    => NotFound(ErrorMsg("Опрос не найден"))
        }
      }

    // ---------- push и уведомления ----------
    case GET -> Root / "api" / "push" / "key" => Ok(KeyResp(push.publicKey))

    case req @ POST -> Root / "api" / "push" / "subscribe" =>
      secured(req) { u =>
        req.as[PushSub].flatMap { s =>
          repo.saveSub(u, s.endpoint, s.keys.p256dh, s.keys.auth).transact(xa) *> Ok(OkResp(true))
        }
      }

    case req @ POST -> Root / "api" / "push" / "unsubscribe" =>
      secured(req) { _ =>
        req.as[UnsubIn].flatMap(b => repo.deleteSub(b.endpoint).transact(xa) *> Ok(OkResp(true)))
      }

    case req @ GET -> Root / "api" / "notifications" =>
      secured(req)(u => repo.notificationsOf(u).transact(xa).flatMap(Ok(_)))

    case req @ POST -> Root / "api" / "notifications" / "read" =>
      secured(req)(u => repo.markRead(u).transact(xa) *> Ok(OkResp(true)))
  }
