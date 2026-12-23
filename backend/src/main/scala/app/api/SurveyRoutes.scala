package app.api

import app.domain.SurveyIn
import app.service.SurveyService
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.Http4sDsl
import org.http4s.headers.{`Content-Disposition`, `Content-Type`}
import org.typelevel.ci.CIString

/** Опросы владельца: /api/surveys */
class SurveyRoutes(svc: SurveyService, guard: Guard) extends Http4sDsl[IO]:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {

    case req @ GET -> Root / "api" / "surveys" =>
      for
        u  <- guard.user(req)
        xs <- svc.list(u)
        r  <- Ok(xs)
      yield r

    case req @ POST -> Root / "api" / "surveys" =>
      for
        u  <- guard.user(req)
        in <- req.as[SurveyIn]
        id <- svc.create(u, in)
        r  <- Created(IdResp(id))
      yield r

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) =>
      for
        u <- guard.user(req)
        s <- svc.owned(u, id)
        r <- Ok(s)
      yield r

    case req @ DELETE -> Root / "api" / "surveys" / LongVar(id) =>
      for
        u <- guard.user(req)
        _ <- svc.delete(u, id)
        r <- Ok(OkResp(true))
      yield r

    case req @ POST -> Root / "api" / "surveys" / LongVar(id) / "publish" =>
      for
        u <- guard.user(req)
        _ <- svc.setStatus(u, id, "published")
        r <- Ok(OkResp(true))
      yield r

    case req @ POST -> Root / "api" / "surveys" / LongVar(id) / "close" =>
      for
        u <- guard.user(req)
        _ <- svc.setStatus(u, id, "closed")
        r <- Ok(OkResp(true))
      yield r

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) / "analytics" =>
      for
        u <- guard.user(req)
        a <- svc.analytics(u, id)
        r <- Ok(a)
      yield r

    case req @ GET -> Root / "api" / "surveys" / LongVar(id) / "export.csv" =>
      for
        u   <- guard.user(req)
        csv <- svc.exportCsv(u, id)
      yield Response[IO](Status.Ok)
        // кодируем как обычный текст, а не как JSON-строку
        .withEntity(csv)(using EntityEncoder.stringEncoder[IO])
        .putHeaders(
          `Content-Type`(MediaType.text.csv, Charset.`UTF-8`),
          `Content-Disposition`("attachment", Map(CIString("filename") -> s"survey-$id.csv"))
        )
  }
