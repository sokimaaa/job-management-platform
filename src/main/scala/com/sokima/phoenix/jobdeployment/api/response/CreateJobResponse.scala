package com.sokima.phoenix.jobdeployment.api.response

import com.sokima.phoenix.jobdeployment.domain.Job
import io.circe.generic.semiauto.deriveEncoder
import io.circe.Encoder

final case class CreateJobResponse(job: Job)

object CreateJobResponse {

  implicit val encoder: Encoder[CreateJobResponse] = deriveEncoder[CreateJobResponse]
}
