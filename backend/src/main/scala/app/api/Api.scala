package app.api

import app.service.{AuthService, NotificationService, SurveyService}
import cats.effect.IO
import cats.syntax.all.*
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl
import org.http4s.implicits.*

/** Собирает все группы маршрутов в одно HTTP-приложение. */
class Api(auth: AuthService, surveys: SurveyService, notifications: NotificationService, guard: Guard) extends Http4sDsl[IO]:

  private val health = HttpRoutes.of[IO] { case GET -> Root / "api" / "health" => Ok(OkResp(true)) }

  val httpApp: HttpApp[IO] =
    ErrorHandler(
      (health <+>
        AuthRoutes(auth).routes <+>
        AccountRoutes(auth, guard).routes <+>
        SurveyRoutes(surveys, guard).routes <+>
        PublicRoutes(surveys, guard).routes <+>
        NotificationRoutes(notifications, guard).routes).orNotFound
    )
