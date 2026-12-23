package app.config

final case class Config(
    port: Int,
    dbUrl: String,
    dbUser: String,
    dbPassword: String,
    jwtSecret: String,
    vapidPublic: String,
    vapidPrivate: String,
    vapidSubject: String
)

object Config:
  private def env(k: String, default: String): String = sys.env.getOrElse(k, default)

  def load: Config = Config(
    port         = env("PORT", "8080").toInt,
    dbUrl        = env("DB_URL", "jdbc:postgresql://localhost:5432/survey"),
    dbUser       = env("DB_USER", "survey"),
    dbPassword   = env("DB_PASSWORD", "survey"),
    jwtSecret    = env("JWT_SECRET", "dev-secret-change-me-please-0123456789"),
    vapidPublic  = env("VAPID_PUBLIC", ""),
    vapidPrivate = env("VAPID_PRIVATE", ""),
    vapidSubject = env("VAPID_SUBJECT", "mailto:admin@example.com")
  )
