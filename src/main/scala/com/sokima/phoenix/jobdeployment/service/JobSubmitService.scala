package com.sokima.phoenix.jobdeployment.service

import cats.effect.kernel.Async
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.client.jobsubmit.JobSubmitClient
import com.sokima.phoenix.jobdeployment.config.AppConfig
import com.sokima.phoenix.jobdeployment.persistence.repository.{
  DeploymentConfigRepository,
  DeploymentRepository
}
import com.sokima.phoenix.jobdeployment.service.live.JobSubmitServiceLive
import com.sokima.phoenix.jobdeployment.service.response.JobSubmitOutcome

import java.util.UUID

trait JobSubmitService[F[_]] {

  def prepareJobSubmitBody(jobId: UUID, requestBody: JobSubmitBody): F[JobSubmitBody]

  def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): F[JobSubmitOutcome]
}

object JobSubmitService {

  def make[F[_]: Async](
      deploymentRepository: DeploymentRepository[F],
      deploymentConfigRepository: DeploymentConfigRepository[F],
      jobSubmitClient: JobSubmitClient[F]
  )(implicit
      appConfig: AppConfig
  ): JobSubmitService[F] =
    new JobSubmitServiceLive[F](deploymentRepository, deploymentConfigRepository, jobSubmitClient)
}
