package com.sokima.phoenix.jobdeployment.client.jobsubmit

import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder}

import java.util.UUID

trait JobSubmitClient[F[_]] {

  def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): F[JobSubmitClientResponse]
}

final case class JobSubmitClientResponse(
    jobId: String
)

object JobSubmitClientResponse {
  private val responseDecoder: Decoder[JobSubmitClientResponse] = deriveDecoder

  implicit val decoder: Decoder[JobSubmitClientResponse] =
    Decoder.instance(_.downField("JobSubmitSuccessResponse").as(responseDecoder))

  implicit val encoder: Encoder[JobSubmitClientResponse] = deriveEncoder
}
