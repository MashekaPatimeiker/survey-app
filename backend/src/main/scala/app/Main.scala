package app

import cats.effect.*
import com.comcast.ip4s.*
import doobie.hikari.HikariTransactor
import doobie.util.ExecutionContexts
import org.flywaydb.core.Flyway
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.implicits.*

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
        repo = Repo()
        push = Push(cfg, repo, xa)
        app  = Routes(repo, xa, Auth(cfg.jwtSecret), push).routes.orNotFound
        _ <- EmberServerBuilder
          .default[IO]
          .withHost(host"0.0.0.0")
          .withPort(Port.fromInt(cfg.port).get)
          .withHttpApp(app)
          .build
      yield ()

    IO.println(s"Сервер запускается на порту ${cfg.port}...") *> server.useForever
