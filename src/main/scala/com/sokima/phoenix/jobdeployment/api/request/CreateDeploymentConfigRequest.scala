package com.sokima.phoenix.jobdeployment.api.request

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder, Json}

final case class CreateDeploymentConfigRequest(
  mainClass: String,
  jarFile: Option[String],
  extraJars: Option[String],
  config: Option[Json]
)

object CreateDeploymentConfigRequest {

  implicit val decoder: Decoder[CreateDeploymentConfigRequest] = deriveDecoder
  implicit val encoder: Encoder[CreateDeploymentConfigRequest] = deriveEncoder
}
