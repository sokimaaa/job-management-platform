package com.sokima.phoenix.jobdeployment

import cats.effect.{ExitCode, IO, IOApp}
import com.sokima.phoenix.jobdeployment.infra.Wiring

object Launcher extends IOApp {

  override def run(args: List[String]): IO[ExitCode] =
    Wiring.server[IO]
      .useForever
      .as(ExitCode.Success)
}
