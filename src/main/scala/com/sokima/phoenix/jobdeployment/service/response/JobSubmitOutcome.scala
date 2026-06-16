package com.sokima.phoenix.jobdeployment.service.response

import com.sokima.phoenix.jobdeployment.client.jobsubmit.JobSubmitClientResponse

sealed trait JobSubmitOutcome

object JobSubmitOutcome {
  case object Accepted                                          extends JobSubmitOutcome
  final case class NotAccepted(errorMessage: String)            extends JobSubmitOutcome
  final case class Completed(response: JobSubmitClientResponse) extends JobSubmitOutcome
}
