package com.sokima.phoenix.jobdeployment.domain

import io.circe.generic.semiauto.deriveEncoder
import io.circe.{Encoder, Json}

import java.util.UUID

final case class DeploymentConfig(
  deploymentId: UUID,
  mainClass: String,
  jarFile: Option[String],
  extraJars: Option[String],
  config: Option[Json]
)

object DeploymentConfig {

  implicit val encoder: Encoder[DeploymentConfig] = deriveEncoder[DeploymentConfig]
}
