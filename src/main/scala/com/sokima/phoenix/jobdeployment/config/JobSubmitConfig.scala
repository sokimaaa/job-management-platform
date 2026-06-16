package com.sokima.phoenix.jobdeployment.config

import scala.concurrent.duration.FiniteDuration

final case class JobSubmitConfig(
  baseUrl: String,
  failFastResponseTimeout: FiniteDuration
)
