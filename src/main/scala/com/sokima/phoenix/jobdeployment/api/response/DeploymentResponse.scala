package com.sokima.phoenix.jobdeployment.api.response

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class DeploymentResponse
  (
    imageLink: String,
    latest: Boolean
  )

object DeploymentResponse {

  implicit val encoder: Encoder[DeploymentResponse] = deriveEncoder
  implicit val decoder: Decoder[DeploymentResponse] = deriveDecoder
}
