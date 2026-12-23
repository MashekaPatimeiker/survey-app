package app.auth

import at.favre.lib.crypto.bcrypt.BCrypt
import pdi.jwt.{JwtAlgorithm, JwtCirce, JwtClaim}

import java.time.Clock

class Auth(secret: String):

  private given Clock = Clock.systemUTC()

  def hash(password: String): String =
    BCrypt.withDefaults().hashToString(12, password.toCharArray)

  def check(password: String, hash: String): Boolean =
    BCrypt.verifyer().verify(password.toCharArray, hash).verified

  def issue(userId: Long): String =
    JwtCirce.encode(
      JwtClaim(subject = Some(userId.toString)).issuedNow.expiresIn(7 * 24 * 3600),
      secret,
      JwtAlgorithm.HS256
    )

  def verify(token: String): Option[Long] =
    JwtCirce
      .decode(token, secret, Seq(JwtAlgorithm.HS256))
      .toOption
      .flatMap(_.subject)
      .flatMap(_.toLongOption)