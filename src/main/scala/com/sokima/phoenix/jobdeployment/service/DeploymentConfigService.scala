package com.sokima.phoenix.jobdeployment.service

import cats.effect.kernel.Sync
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{
  CreateDeploymentConfigRequest,
  PatchDeploymentConfigRequest
}
import com.sokima.phoenix.jobdeployment.api.response.DeploymentConfigResponse
import com.sokima.phoenix.jobdeployment.api.response.error._
import com.sokima.phoenix.jobdeployment.domain.{Deployment, DeploymentConfig}
import com.sokima.phoenix.jobdeployment.persistence.repository.{
  DeploymentConfigRepository,
  DeploymentRepository
}
import com.sokima.phoenix.jobdeployment.service.ops.JsonOps

import java.util.UUID

trait DeploymentConfigService[F[_]] {

  def create(
      jobId: UUID,
      deploymentId: UUID,
      request: CreateDeploymentConfigRequest
  ): F[DeploymentConfigResponse]

  def createForLatest(
      jobId: UUID,
      request: CreateDeploymentConfigRequest
  ): F[DeploymentConfigResponse]

  def patch(
      jobId: UUID,
      deploymentId: UUID,
      request: PatchDeploymentConfigRequest
  ): F[DeploymentConfigResponse]

  def patchForLatest(
      jobId: UUID,
      request: PatchDeploymentConfigRequest
  ): F[DeploymentConfigResponse]
}

object DeploymentConfigService {

  def make[F[_]: Sync](
      deploymentRepository: DeploymentRepository[F],
      deploymentConfigRepository: DeploymentConfigRepository[F]
  ): DeploymentConfigService[F] =
    new DeploymentConfigServiceLive[F](deploymentRepository, deploymentConfigRepository)
}

final case class DeploymentConfigServiceLive[F[_]: Sync](
    deploymentRepository: DeploymentRepository[F],
    deploymentConfigRepository: DeploymentConfigRepository[F]
) extends DeploymentConfigService[F]
    with JsonOps {

  override def create(
      jobId: UUID,
      deploymentId: UUID,
      request: CreateDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    createForResolvedDeployment(resolveDeployment(jobId, deploymentId), request)

  override def createForLatest(
      jobId: UUID,
      request: CreateDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    createForResolvedDeployment(resolveLatestDeployment(jobId), request)

  private def createForResolvedDeployment(
      deploymentF: F[Deployment],
      request: CreateDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    for {
      deployment     <- deploymentF
      existingConfig <- deploymentConfigRepository.findByDeploymentId(deployment.id)
      _ <- existingConfig.fold(Sync[F].unit)(_ =>
        Sync[F].raiseError[Unit](ConfigAlreadyExists(deployment.id.toString))
      )
      config = DeploymentConfig(
        deploymentId = deployment.id,
        mainClass = request.mainClass,
        jarFile = request.jarFile,
        extraJars = request.extraJars,
        config = request.config
      )
      persistedConfig <- deploymentConfigRepository.create(config)
    } yield DeploymentConfigResponse(persistedConfig)

  override def patch(
      jobId: UUID,
      deploymentId: UUID,
      request: PatchDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    patchForResolvedDeployment(resolveDeployment(jobId, deploymentId), request)

  override def patchForLatest(
      jobId: UUID,
      request: PatchDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    patchForResolvedDeployment(resolveLatestDeployment(jobId), request)

  private def patchForResolvedDeployment(
      deploymentF: F[Deployment],
      request: PatchDeploymentConfigRequest
  ): F[DeploymentConfigResponse] =
    for {
      _          <- ensurePatchIsNotEmpty(request)
      deployment <- deploymentF
      existingConfig <- deploymentConfigRepository.findByDeploymentId(deployment.id).flatMap {
        _.liftTo[F](ConfigNotFound(deployment.id.toString))
      }
      mergedConfig = existingConfig.copy(
        mainClass = request.mainClass.getOrElse(existingConfig.mainClass),
        jarFile = request.jarFile.orElse(existingConfig.jarFile),
        extraJars = request.extraJars.orElse(existingConfig.extraJars),
        config = request.config.orElse(existingConfig.config)
      )
      updatedConfig <- deploymentConfigRepository.update(mergedConfig)
    } yield DeploymentConfigResponse(updatedConfig)

  private def resolveDeployment(jobId: UUID, deploymentId: UUID): F[Deployment] =
    deploymentRepository.findByIdAndJobId(deploymentId, jobId).flatMap {
      _.liftTo[F](DeploymentNotFound(jobId.toString, deploymentId.toString))
    }

  private def resolveLatestDeployment(jobId: UUID): F[Deployment] =
    deploymentRepository.findLatestByJobId(jobId).flatMap {
      _.liftTo[F](LatestDeploymentNotFound(jobId.toString))
    }

  private def ensurePatchIsNotEmpty(request: PatchDeploymentConfigRequest): F[Unit] =
    if (request.isEmpty) {
      Sync[F].raiseError(EmptyConfigPatch)
    } else {
      Sync[F].unit
    }
}
