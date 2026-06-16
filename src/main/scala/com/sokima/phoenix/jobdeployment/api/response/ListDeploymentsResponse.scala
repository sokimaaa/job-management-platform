package com.sokima.phoenix.jobdeployment.api.response

import io.circe.Encoder
import io.circe.generic.semiauto.deriveEncoder

import java.util.UUID

final case class ListDeploymentsResponse(jobId: UUID, deployments: List[DeploymentResponse])

object ListDeploymentsResponse {

  implicit val encoder: Encoder[ListDeploymentsResponse] = deriveEncoder
}
