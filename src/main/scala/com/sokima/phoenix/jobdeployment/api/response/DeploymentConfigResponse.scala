package com.sokima.phoenix.jobdeployment.api.response

import com.sokima.phoenix.jobdeployment.domain.DeploymentConfig
import io.circe.Encoder
import io.circe.generic.semiauto.deriveEncoder

final case class DeploymentConfigResponse(config: DeploymentConfig)

object DeploymentConfigResponse {

  implicit val encoder: Encoder[DeploymentConfigResponse] = deriveEncoder
}
