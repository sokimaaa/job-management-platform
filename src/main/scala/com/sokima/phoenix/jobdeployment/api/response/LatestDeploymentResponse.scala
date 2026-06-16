package com.sokima.phoenix.jobdeployment.api.response

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder}

import java.util.UUID

case class LatestDeploymentResponse
  (
    jobId: UUID,
    deployment: Option[DeploymentResponse]
  )

object LatestDeploymentResponse {

  implicit val encoder: Encoder[LatestDeploymentResponse] = deriveEncoder
  implicit val decoder: Decoder[LatestDeploymentResponse] = deriveDecoder
}
