package com.sokima.phoenix.jobdeployment.api.response

import com.sokima.phoenix.jobdeployment.domain.Deployment
import io.circe.Encoder
import io.circe.generic.semiauto.deriveEncoder

final case class CreateDeploymentResponse(deployment: Deployment)

object CreateDeploymentResponse {

  implicit val encoder: Encoder[CreateDeploymentResponse] = deriveEncoder
}
