package com.sokima.phoenix.jobdeployment.api

import cats.effect.kernel.Async
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.api.response.JobSubmitDryRunResponse
import com.sokima.phoenix.jobdeployment.api.response.error.{
  ApiErrorHandling,
  SubmitValidationFailed
}
import com.sokima.phoenix.jobdeployment.service.JobSubmitService
import com.sokima.phoenix.jobdeployment.service.response.JobSubmitOutcome
import org.http4s.HttpRoutes
import org.http4s.circe.CirceEntityCodec.{circeEntityDecoder, circeEntityEncoder}
import org.http4s.dsl.Http4sDsl

case class JobSubmitRoutes[F[_]: Async](jobSubmitService: JobSubmitService[F])
    extends Http4sDsl[F]
    with ApiErrorHandling[F] {

  val routes: HttpRoutes[F] = HttpRoutes.of[F] {
    case req @ POST -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "submit" =>
      req
        .as[JobSubmitBody]
        .flatMap(jobSubmitService.submitJob(jobId, _))
        .flatMap {
          case JobSubmitOutcome.Accepted                  => Accepted()
          case JobSubmitOutcome.Completed(clientResponse) => Created(clientResponse)
          case JobSubmitOutcome.NotAccepted(error)        => UnprocessableEntity(error)
        }
        .handleErrorWith(handleApiError)

    case req @ POST -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "submit" / "dry" =>
      req
        .as[JobSubmitBody]
        .flatMap(jobSubmitService.prepareJobSubmitBody(jobId, _))
        .map(JobSubmitDryRunResponse.Valid(_))
        .flatMap(Ok(_))
        .recoverWith { case SubmitValidationFailed(body: JobSubmitBody, reason) =>
          UnprocessableEntity(JobSubmitDryRunResponse.Invalid(reason, body))
        }
        .handleErrorWith(handleApiError)
  }
}
