package com.sokima.phoenix.jobdeployment.api

import cats.effect.kernel.Async
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{CreateDeploymentConfigRequest, PatchDeploymentConfigRequest}
import com.sokima.phoenix.jobdeployment.api.response.error.ApiErrorHandling
import com.sokima.phoenix.jobdeployment.service.DeploymentConfigService
import org.http4s.HttpRoutes
import org.http4s.circe.CirceEntityCodec.{circeEntityDecoder, circeEntityEncoder}
import org.http4s.dsl.Http4sDsl

case class DeploymentConfigRoutes[F[_]: Async](deploymentConfigService: DeploymentConfigService[F])
    extends Http4sDsl[F]
    with ApiErrorHandling[F] {

  val routes: HttpRoutes[F] = HttpRoutes.of[F] {
    case req @ POST -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" / UUIDVar(deploymentId) / "configs" =>
      req
        .as[CreateDeploymentConfigRequest]
        .flatMap(deploymentConfigService.create(jobId, deploymentId, _))
        .flatMap(Created(_))
        .handleErrorWith(handleApiError)

    case req @ POST -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" / "latest" / "configs" =>
      req
        .as[CreateDeploymentConfigRequest]
        .flatMap(deploymentConfigService.createForLatest(jobId, _))
        .flatMap(Created(_))
        .handleErrorWith(handleApiError)

    case req @ PATCH -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" / UUIDVar(deploymentId) / "configs" =>
      req
        .as[PatchDeploymentConfigRequest]
        .flatMap(deploymentConfigService.patch(jobId, deploymentId, _))
        .flatMap(Ok(_))
        .handleErrorWith(handleApiError)

    case req @ PATCH -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" / "latest" / "configs" =>
      req
        .as[PatchDeploymentConfigRequest]
        .flatMap(deploymentConfigService.patchForLatest(jobId, _))
        .flatMap(Ok(_))
        .handleErrorWith(handleApiError)
  }
}
