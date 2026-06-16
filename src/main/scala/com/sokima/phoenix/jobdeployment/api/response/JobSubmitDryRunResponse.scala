package com.sokima.phoenix.jobdeployment.api.response

import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import io.circe.Codec
import io.circe.generic.semiauto.deriveCodec

sealed trait JobSubmitDryRunResponse

object JobSubmitDryRunResponse {

  case class Valid(body: JobSubmitBody) extends JobSubmitDryRunResponse

  case class Invalid(reason: String, body: JobSubmitBody) extends JobSubmitDryRunResponse

  implicit val codecValid: Codec[JobSubmitDryRunResponse.Valid] = deriveCodec
  implicit val codecInvalid: Codec[JobSubmitDryRunResponse.Invalid] = deriveCodec
}
