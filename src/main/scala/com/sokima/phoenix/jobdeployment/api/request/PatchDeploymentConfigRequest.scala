package com.sokima.phoenix.jobdeployment.api.request

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder, Json}

final case class PatchDeploymentConfigRequest(
  mainClass: Option[String],
  jarFile: Option[String],
  extraJars: Option[String],
  config: Option[Json]
) {

  def isEmpty: Boolean =
      mainClass.isEmpty &&
      jarFile.isEmpty &&
      extraJars.isEmpty &&
      config.isEmpty
}

object PatchDeploymentConfigRequest {

  implicit val decoder: Decoder[PatchDeploymentConfigRequest] = deriveDecoder
  implicit val encoder: Encoder[PatchDeploymentConfigRequest] = deriveEncoder
}
