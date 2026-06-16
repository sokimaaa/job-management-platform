package com.sokima.phoenix.jobdeployment.api.request

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder}

import java.util.UUID

final case class CreateDeploymentRequest
  (
    jobId: UUID,
    imageLink: String
  )

object CreateDeploymentRequest {

  implicit val decoder: Decoder[CreateDeploymentRequest] = deriveDecoder
  implicit val encoder: Encoder[CreateDeploymentRequest] = deriveEncoder
}
