package app

import app.api.{Api, Guard}
import app.auth.Auth
import app.config.Config
import app.push.Push
import app.repository.{NotificationRepository, SurveyRepository, UserRepository}
import app.service.{AuthService, NotificationService, SurveyService}
import cats.effect.*
import com.comcast.ip4s.*
import doobie.hikari.HikariTransactor
import doobie.util.ExecutionContexts
import org.flywaydb.core.Flyway
import org.http4s.ember.server.EmberServerBuilder

/** Точка входа и «корень композиции»: здесь создаются и связываются все слои. */
object Main extends IOApp.Simple:

  def run: IO[Unit] =
    val cfg = Config.load

    val server =
      for
        ec <- ExecutionContexts.fixedThreadPool[IO](8)
        xa <- HikariTransactor.newHikariTransactor[IO]("org.postgresql.Driver", cfg.dbUrl, cfg.dbUser, cfg.dbPassword, ec)
        _ <- Resource.eval(
          IO.blocking(Flyway.configure().dataSource(cfg.dbUrl, cfg.dbUser, cfg.dbPassword).load().migrate()).void
        )
        // repository
        users     = UserRepository()
        surveys   = SurveyRepository()
        notifRepo = NotificationRepository()
        // infrastructure
        auth = Auth(cfg.jwtSecret)
        push = Push(cfg, notifRepo, xa)
        // service
        notifications = NotificationService(notifRepo, push, xa)
        authService   = AuthService(users, xa, auth)
        surveyService = SurveyService(surveys, notifications, xa)
        // api
        api = Api(authService, surveyService, notifications, Guard(auth))
        _ <- EmberServerBuilder
          .default[IO]
          .withHost(host"0.0.0.0")
          .withPort(Port.fromInt(cfg.port).get)
          .withHttpApp(api.httpApp)
          .build
      yield ()

    IO.println(s"Сервер запускается на порту ${cfg.port}...") *> server.useForever
