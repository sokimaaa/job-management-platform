package com.sokima.phoenix.jobdeployment.config

import cats.effect.kernel.Sync
import cats.syntax.either._
import pureconfig.ConfigSource
import pureconfig.generic.auto._

final case class AppConfig(server: ServerConfig, postgres: PostgresConfig, jobSubmit: JobSubmitConfig)

object AppConfig {

  def load[F[_]: Sync]: F[AppConfig] = ConfigSource.default.load[AppConfig]
    .leftMap(err => new RuntimeException(err.prettyPrint()))
    .liftTo[F]
}
