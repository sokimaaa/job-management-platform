package com.sokima.phoenix.jobdeployment.service

import cats.effect.kernel.{Clock, Sync}
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{CreateJobRequest, GetJobRequest}
import com.sokima.phoenix.jobdeployment.api.response.{CreateJobResponse, GetJobResponse}
import com.sokima.phoenix.jobdeployment.domain.Job
import com.sokima.phoenix.jobdeployment.persistence.repository.{DeploymentConfigRepository, DeploymentRepository, JobRepository}

import java.util.UUID

trait JobService[F[_]] {

  def create(request: CreateJobRequest): F[CreateJobResponse]

  def get(request: GetJobRequest): F[Option[GetJobResponse]]
}

object JobService {

  def make[F[_]: Sync](
    jobRepository: JobRepository[F],
    deploymentRepository: DeploymentRepository[F],
    deploymentConfigRepository: DeploymentConfigRepository[F]
  ): JobService[F] =
    new JobServiceLive[F](jobRepository, deploymentRepository, deploymentConfigRepository)
}

case class JobServiceLive[F[_]: Sync](
  jobRepository: JobRepository[F],
  deploymentRepository: DeploymentRepository[F],
  deploymentConfigRepository: DeploymentConfigRepository[F]
) extends JobService[F] {

  override def create(request: CreateJobRequest): F[CreateJobResponse] =
    for {
      job <- newJob(request)
      persistedJob <- jobRepository.create(job)
    } yield CreateJobResponse(persistedJob)

  override def get(request: GetJobRequest): F[Option[GetJobResponse]] =
    jobRepository.findById(request.jobId).flatMap {
      case Some(job) =>
        for {
          hasDeployment <- deploymentRepository.existsByJobId(job.id)
          hasConfig <- deploymentConfigRepository.existsByJobId(job.id)
        } yield Some(toGetJobResponse(job, hasConfig, hasDeployment))
      case None =>
        Sync[F].pure(None)
    }

  private def newJob(request: CreateJobRequest): F[Job] =
    for {
      jobId <- Sync[F].delay(UUID.randomUUID())
      createdAt <- Clock[F].realTimeInstant
    } yield Job(
      id = jobId,
      name = request.name,
      framework = request.framework,
      createdAt = createdAt
    )

  private def toGetJobResponse(job: Job, hasConfig: Boolean, hasDeployment: Boolean): GetJobResponse =
    GetJobResponse(
      jobId = job.id,
      name = job.name,
      framework = job.framework,
      hasConfig = hasConfig,
      hasDeployment = hasDeployment
    )
}
