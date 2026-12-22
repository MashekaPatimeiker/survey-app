ThisBuild / scalaVersion := "3.3.4"
ThisBuild / version      := "1.0.0"

val http4sV = "0.23.30"
val circeV  = "0.14.10"
val doobieV = "1.0.0-RC6"

lazy val root = (project in file("."))
  .settings(
    name := "survey-backend",
    libraryDependencies ++= Seq(
      "org.http4s"      %% "http4s-ember-server" % http4sV,
      "org.http4s"      %% "http4s-dsl"          % http4sV,
      "org.http4s"      %% "http4s-circe"        % http4sV,
      "io.circe"        %% "circe-generic"       % circeV,
      "io.circe"        %% "circe-parser"        % circeV,
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "com.github.jwt-scala" %% "jwt-circe" % "10.0.1",
      "at.favre.lib" % "bcrypt" % "0.10.2",
      "org.tpolecat"    %% "doobie-core"         % doobieV,
      "org.tpolecat"    %% "doobie-hikari"       % doobieV,
      "org.tpolecat"    %% "doobie-postgres"     % doobieV,
      "org.postgresql"   % "postgresql"          % "42.7.4",
      "org.flywaydb"     % "flyway-core"         % "10.20.1",
      "org.flywaydb"     % "flyway-database-postgresql" % "10.20.1",
      "com.github.jwt-scala" %% "jwt-circe"      % "10.0.1",
      "at.favre.lib"     % "bcrypt"              % "0.10.2",
      "nl.martijndwars"  % "web-push"            % "5.1.1",
      "org.bouncycastle" % "bcprov-jdk18on"      % "1.78.1",
      "ch.qos.logback"   % "logback-classic"     % "1.5.8"
    ),
    Compile / run / fork := true
  )
