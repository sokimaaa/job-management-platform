package com.sokima.phoenix.jobdeployment.api.response

import io.circe.Encoder
import io.circe.generic.semiauto.deriveEncoder

import java.util.UUID

final case class GetJobResponse(
  jobId: UUID,
  name: String,
  framework: String,
  hasConfig: Boolean,
  hasDeployment: Boolean
)

object GetJobResponse {

  implicit val encoder: Encoder[GetJobResponse] = deriveEncoder
}
