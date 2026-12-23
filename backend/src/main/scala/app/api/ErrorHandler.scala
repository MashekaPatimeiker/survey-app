package app.api

import app.domain.AppError
import cats.effect.IO
import io.circe.generic.auto.*
import org.http4s.*
import org.http4s.circe.CirceEntityCodec.*

/** Единое место, где бизнес-ошибки превращаются в HTTP-статусы. */
object ErrorHandler:

  private def status(e: AppError): Status = e match
    case _: AppError.Invalid      => Status.BadRequest
    case _: AppError.Unauthorized => Status.Unauthorized
    case _: AppError.Forbidden    => Status.Forbidden
    case _: AppError.NotFound     => Status.NotFound
    case _: AppError.Conflict     => Status.Conflict
    case _: AppError.Gone         => Status.Gone

  def apply(app: HttpApp[IO]): HttpApp[IO] =
    app.mapF[IO, Response[IO]](_.handleErrorWith {
      case e: AppError => IO.pure(Response[IO](status(e)).withEntity(ErrorMsg(e.getMessage)))
      case other       => IO.raiseError(other)
    })
