package com.sokima.phoenix.jobdeployment.api

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.{CreateDeploymentRequest, GetLatestDeploymentRequest, ListDeploymentsRequest}
import com.sokima.phoenix.jobdeployment.api.response.{CreateDeploymentResponse, DeploymentResponse, LatestDeploymentResponse, ListDeploymentsResponse}
import com.sokima.phoenix.jobdeployment.domain.Deployment
import com.sokima.phoenix.jobdeployment.service.DeploymentService
import io.circe.Json
import io.circe.parser.parse
import org.http4s.Method.{GET, POST}
import org.http4s.circe.CirceEntityCodec.circeEntityEncoder
import org.http4s.implicits._
import org.http4s.{Request, Status}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.time.Instant
import java.util.UUID

class DeploymentRoutesSpec extends AnyFunSuite with Matchers {

  test("POST /api/v1/jobs/{jobId}/deployments returns created deployment payload") {
    val jobId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val deployment = Deployment(
      id = UUID.fromString("44444444-4444-4444-4444-444444444444"),
      jobId = jobId,
      imageLink = "registry.example.com/job:1.0.0",
      createdAt = Instant.parse("2026-01-02T00:00:00Z")
    )
    val service = new StubDeploymentService(
      createResponse = CreateDeploymentResponse(deployment),
      listResponse = ListDeploymentsResponse(jobId, Nil),
      latestResponse = LatestDeploymentResponse(jobId, None)
    )

    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs/33333333-3333-3333-3333-333333333333/deployments")
      .withEntity(CreateDeploymentRequest(jobId = jobId, imageLink = "registry.example.com/job:1.0.0"))

    val response = DeploymentRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Created
    parse(body) shouldBe Right(
      Json.obj(
        "deployment" -> Json.obj(
          "id" -> Json.fromString("44444444-4444-4444-4444-444444444444"),
          "jobId" -> Json.fromString("33333333-3333-3333-3333-333333333333"),
          "imageLink" -> Json.fromString("registry.example.com/job:1.0.0"),
          "createdAt" -> Json.fromString("2026-01-02T00:00:00Z")
        )
      )
    )
  }

  test("GET /api/v1/jobs/{jobId}/deployments/latest returns latest deployment payload") {
    val jobId = UUID.fromString("55555555-5555-5555-5555-555555555555")
    val service = new StubDeploymentService(
      createResponse = throw new IllegalStateException("create should not be called"),
      listResponse = ListDeploymentsResponse(jobId, Nil),
      latestResponse = LatestDeploymentResponse(
        jobId = jobId,
        deployment = Some(DeploymentResponse(imageLink = "registry.example.com/job:2.0.0", latest = true))
      )
    )

    val request = Request[IO](method = GET, uri = uri"/api/v1/jobs/55555555-5555-5555-5555-555555555555/deployments/latest")

    val response = DeploymentRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Ok
    parse(body) shouldBe Right(
      Json.obj(
        "jobId" -> Json.fromString("55555555-5555-5555-5555-555555555555"),
        "deployment" -> Json.obj(
          "imageLink" -> Json.fromString("registry.example.com/job:2.0.0"),
          "latest" -> Json.True
        )
      )
    )
  }

  private final class StubDeploymentService(
    createResponse: => CreateDeploymentResponse,
    listResponse: ListDeploymentsResponse,
    latestResponse: LatestDeploymentResponse
  ) extends DeploymentService[IO] {

    override def create(request: CreateDeploymentRequest): IO[CreateDeploymentResponse] = IO.pure(createResponse)

    override def list(request: ListDeploymentsRequest): IO[ListDeploymentsResponse] = IO.pure(listResponse)

    override def getLatestDeployment(request: GetLatestDeploymentRequest): IO[LatestDeploymentResponse] =
      IO.pure(latestResponse)
  }
}
