ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "3.3.9"

lazy val root = (project in file("."))
  .settings(
    name := "survey-app"
  )
