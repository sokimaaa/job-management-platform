package com.sokima.phoenix.jobdeployment.service.live

import cats.data.OptionT
import cats.effect.kernel.{Async, Deferred, Temporal}
import cats.implicits.{catsSyntaxApplicativeError, toFlatMapOps, toFunctorOps}
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.api.response.error.SubmitValidationFailed
import com.sokima.phoenix.jobdeployment.client.jobsubmit.{
  JobSubmitClient,
  JobSubmitClientResponse
}
import com.sokima.phoenix.jobdeployment.config.AppConfig
import com.sokima.phoenix.jobdeployment.persistence.repository.{
  DeploymentConfigRepository,
  DeploymentRepository
}
import com.sokima.phoenix.jobdeployment.service.JobSubmitService
import com.sokima.phoenix.jobdeployment.service.ops.JsonOps
import com.sokima.phoenix.jobdeployment.service.response.JobSubmitOutcome

import java.util.UUID

final case class JobSubmitServiceLive[F[_]: Async](
    deploymentRepository: DeploymentRepository[F],
    deploymentConfigRepository: DeploymentConfigRepository[F],
    jobSubmitClient: JobSubmitClient[F]
)(implicit
    appConfig: AppConfig
) extends JobSubmitService[F]
    with JsonOps {

  override def prepareJobSubmitBody(jobId: UUID, requestBody: JobSubmitBody): F[JobSubmitBody] =
    for {
      latestDeployment <- deploymentRepository.findLatestByJobId(jobId)
      latestConfig <- latestDeployment match {
        case Some(deployment) =>
          OptionT(deploymentConfigRepository.findByDeploymentId(deployment.id))
            .orElseF(deploymentConfigRepository.findLatestByJobId(jobId))
            .value
        case None => Async[F].pure(None)
      }
      preparedBody = JobSubmitBody(
        mainClass = requestBody.mainClass.orElse(latestConfig.map(_.mainClass)),
        containerImage = requestBody.containerImage.orElse(latestDeployment.map(_.imageLink)),
        jarFile = requestBody.jarFile.orElse(latestConfig.flatMap(_.jarFile)),
        extraJars = requestBody.extraJars.orElse(latestConfig.flatMap(_.extraJars)),
        params = mergeJson(latestConfig.flatMap(_.config), requestBody.params)
      )
      _ <- validateJobSubmitBody(preparedBody)
    } yield preparedBody

  override def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): F[JobSubmitOutcome] =
    (for {
      preparedBody <- prepareJobSubmitBody(jobId, jobSubmitBody)
      _            <- validateJobSubmitBody(preparedBody)
      deferred <- Deferred[F, Either[
        Throwable,
        JobSubmitClientResponse
      ]]
      _ <- Async[F].start(
        jobSubmitClient.submitJob(jobId, preparedBody).attempt.flatMap(deferred.complete).void
      )
      raceResult <- Temporal[F]
        .race(deferred.get, Temporal[F].sleep(appConfig.jobSubmit.failFastResponseTimeout))
      outcome <- raceResult match {
        case Left(result) =>
          result.fold(
            Async[F].raiseError[JobSubmitOutcome],
            response => Async[F].pure[JobSubmitOutcome](JobSubmitOutcome.Completed(response))
          )
        case Right(_) => Async[F].pure[JobSubmitOutcome](JobSubmitOutcome.Accepted)
      }
    } yield outcome).handleErrorWith {
      case SubmitValidationFailed(_, message) =>
        Async[F].pure(JobSubmitOutcome.NotAccepted(message))
      case error => Async[F].raiseError(error)
    }

  private def validateJobSubmitBody(body: JobSubmitBody): F[Unit] = {
    validationErrors(body) match {
      case Nil    => Async[F].unit
      case errors => Async[F].raiseError(SubmitValidationFailed(body, errors.mkString("; ")))
    }
  }

  private def validationErrors(body: JobSubmitBody): List[String] = {
    val missingRequiredFields = List(
      "mainClass"      -> body.mainClass,
      "containerImage" -> body.containerImage,
      "jarFile"        -> body.jarFile,
      "params"         -> body.params
    ).collect { case (fieldName, None) => s"Missing required field: $fieldName" }

    val invalidParams = body.params.toList.flatMap {
      case json if !json.isObject =>
        List("Field params must be a JSON object with string values")
      case _ => Nil
    }

    missingRequiredFields ++ invalidParams
  }
}
