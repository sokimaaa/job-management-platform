package com.sokima.phoenix.jobdeployment.infra

import cats.effect.kernel.Async
import com.sokima.phoenix.jobdeployment.client.jobsubmit.HttpJobSubmitClient
import com.sokima.phoenix.jobdeployment.config.AppConfig
import com.sokima.phoenix.jobdeployment.persistence.repository.postgres.{
  PostgresDeploymentConfigRepository,
  PostgresDeploymentRepository,
  PostgresJobRepository
}
import com.sokima.phoenix.jobdeployment.service.{
  DeploymentConfigService,
  DeploymentService,
  JobService,
  JobSubmitService
}
import doobie.util.transactor.Transactor
import org.http4s.client.Client

case class AppContext[F[_]](
    jobService: JobService[F],
    deploymentService: DeploymentService[F],
    deploymentConfigService: DeploymentConfigService[F],
    jobSubmitService: JobSubmitService[F]
)

object AppContext {

  def make[F[_]: Async](implicit
      xa: Transactor[F],
      httpClient: Client[F],
      appConfig: AppConfig
  ): AppContext[F] = {
    val jobRepo              = PostgresJobRepository.make[F]
    val deploymentRepo       = PostgresDeploymentRepository.make[F]
    val deploymentConfigRepo = PostgresDeploymentConfigRepository.make[F]
    val jobSubmitClient      = HttpJobSubmitClient.make[F]

    val jobSvc              = JobService.make[F](jobRepo, deploymentRepo, deploymentConfigRepo)
    val deploymentSvc       = DeploymentService.make[F](deploymentRepo)
    val deploymentConfigSvc = DeploymentConfigService.make[F](deploymentRepo, deploymentConfigRepo)
    val jobSubmitSvc =
      JobSubmitService.make[F](deploymentRepo, deploymentConfigRepo, jobSubmitClient)

    AppContext[F](
      jobService = jobSvc,
      deploymentService = deploymentSvc,
      deploymentConfigService = deploymentConfigSvc,
      jobSubmitService = jobSubmitSvc
    )
  }
}
