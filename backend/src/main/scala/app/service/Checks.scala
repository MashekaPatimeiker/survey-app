package app.service

import cats.effect.IO

/** Проверка условия: если не выполнено — IO завершается ошибкой. */
def ensure(cond: Boolean, err: => Throwable): IO[Unit] =
  if cond then IO.unit else IO.raiseError(err)
