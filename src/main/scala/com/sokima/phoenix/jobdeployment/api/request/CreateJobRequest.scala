package com.sokima.phoenix.jobdeployment.api.request

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder}

final case class CreateJobRequest
  (
    name: String,
    framework: String
  )

object CreateJobRequest {

  implicit val encoder: Encoder[CreateJobRequest] = deriveEncoder
  implicit val decoder: Decoder[CreateJobRequest] = deriveDecoder
}
