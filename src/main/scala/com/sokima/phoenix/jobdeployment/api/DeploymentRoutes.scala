package com.sokima.phoenix.jobdeployment.api

import cats.effect.kernel.Async
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{CreateDeploymentRequest, GetLatestDeploymentRequest, ListDeploymentsRequest}
import com.sokima.phoenix.jobdeployment.service.DeploymentService
import org.http4s.HttpRoutes
import org.http4s.circe.CirceEntityCodec.{circeEntityDecoder, circeEntityEncoder}
import org.http4s.dsl.Http4sDsl

case class DeploymentRoutes[F[_]: Async](deploymentService: DeploymentService[F]) extends Http4sDsl[F] {

  val routes: HttpRoutes[F] = HttpRoutes.of[F] {
    case GET -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" =>
      deploymentService.list(ListDeploymentsRequest(jobId)).flatMap(Ok(_))

    case GET -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" / "latest" =>
      deploymentService.getLatestDeployment(GetLatestDeploymentRequest(jobId)).flatMap(Ok(_))

    case req @ POST -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) / "deployments" =>
      req
        .as[CreateDeploymentRequest]
        .map(_.copy(jobId = jobId))
        .flatMap(deploymentService.create)
        .flatMap(Created(_))
  }
}
