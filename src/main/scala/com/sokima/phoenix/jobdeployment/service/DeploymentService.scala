package com.sokima.phoenix.jobdeployment.service

import cats.effect.kernel.{Clock, Sync}
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{CreateDeploymentRequest, GetLatestDeploymentRequest, ListDeploymentsRequest}
import com.sokima.phoenix.jobdeployment.api.response.{CreateDeploymentResponse, DeploymentResponse, LatestDeploymentResponse, ListDeploymentsResponse}
import com.sokima.phoenix.jobdeployment.domain.Deployment
import com.sokima.phoenix.jobdeployment.persistence.repository.DeploymentRepository

import java.util.UUID

trait DeploymentService[F[_]] {

  def create(request: CreateDeploymentRequest): F[CreateDeploymentResponse]

  def list(request: ListDeploymentsRequest): F[ListDeploymentsResponse]

  def getLatestDeployment(request: GetLatestDeploymentRequest): F[LatestDeploymentResponse]
}

object DeploymentService {

  def make[F[_]: Sync](deploymentRepository: DeploymentRepository[F]): DeploymentService[F] =
    new DeploymentServiceLive[F](deploymentRepository)
}

case class DeploymentServiceLive[F[_]: Sync](deploymentRepository: DeploymentRepository[F]) extends DeploymentService[F] {
  override def create(request: CreateDeploymentRequest): F[CreateDeploymentResponse] =
    for {
      deployment <- newDeployment(request)
      persistedDeployment <- deploymentRepository.create(deployment)
    } yield CreateDeploymentResponse(persistedDeployment)

  override def list(request: ListDeploymentsRequest): F[ListDeploymentsResponse] =
    deploymentRepository.findByJobIdOrderedByCreatedAt(request.jobId).map(toListDeploymentsResponse(request.jobId, _))

  override def getLatestDeployment(request: GetLatestDeploymentRequest): F[LatestDeploymentResponse] =
    deploymentRepository.findLatestByJobId(request.jobId)
      .map(toLatestDeploymentResponse(request.jobId, _))

  private def newDeployment(request: CreateDeploymentRequest): F[Deployment] =
    for {
      deploymentId <- Sync[F].delay(UUID.randomUUID())
      createdAt <- Clock[F].realTimeInstant
    } yield Deployment(
      id = deploymentId,
      jobId = request.jobId,
      imageLink = request.imageLink,
      createdAt = createdAt
    )

  private def toListDeploymentsResponse(jobId: UUID, deployments: List[Deployment]): ListDeploymentsResponse = {
    val latestDeploymentId = deployments.maxByOption(_.createdAt).map(_.id)

    ListDeploymentsResponse(
      jobId = jobId,
      deployments = deployments.map { deployment =>
        DeploymentResponse(
          imageLink = deployment.imageLink,
          latest = latestDeploymentId.contains(deployment.id)
        )
      }
    )
  }

  private def toLatestDeploymentResponse(jobId: UUID, optDeployment: Option[Deployment]): LatestDeploymentResponse =
    LatestDeploymentResponse(
      jobId = jobId,
      deployment = optDeployment.map { deployment =>
        DeploymentResponse(
          imageLink = deployment.imageLink,
          latest = true
        )
      }
    )
}
