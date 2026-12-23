package app.api

import app.service.SurveyService
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl

/** Прохождение опроса респондентом: /api/public/surveys/{slug} */
class PublicRoutes(svc: SurveyService, guard: Guard) extends Http4sDsl[IO]:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case GET -> Root / "api" / "public" / "surveys" / slug =>
      for
        s <- svc.publicSurvey(slug)
        r <- Ok(s)
      yield r

    case req @ POST -> Root / "api" / "public" / "surveys" / slug / "responses" =>
      for
        in <- req.as[SubmitIn]
        _  <- svc.submit(slug, guard.userId(req), in.answers) // авторизация необязательна
        r  <- Ok(OkResp(true))
      yield r
  }
