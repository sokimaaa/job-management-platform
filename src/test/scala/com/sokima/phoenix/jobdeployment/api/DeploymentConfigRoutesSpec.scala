package com.sokima.phoenix.jobdeployment.api

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.{CreateDeploymentConfigRequest, PatchDeploymentConfigRequest}
import com.sokima.phoenix.jobdeployment.api.response.DeploymentConfigResponse
import com.sokima.phoenix.jobdeployment.api.response.error.ConfigNotFound
import com.sokima.phoenix.jobdeployment.domain.DeploymentConfig
import com.sokima.phoenix.jobdeployment.service.DeploymentConfigService
import io.circe.Json
import io.circe.parser.parse
import org.http4s.Method.{PATCH, POST}
import org.http4s.circe.CirceEntityCodec.circeEntityEncoder
import org.http4s.implicits._
import org.http4s.{Request, Status}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.util.UUID

class DeploymentConfigRoutesSpec extends AnyFunSuite with Matchers {

  test("POST /api/v1/jobs/{jobId}/deployments/{deploymentId}/configs returns created config payload") {
    val jobId = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val deploymentId = UUID.fromString("77777777-7777-7777-7777-777777777777")
    val config = DeploymentConfig(
      deploymentId = deploymentId,
      mainClass = "com.example.Main",
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = Some("s3://bucket/lib.jar"),
      config = Some(Json.obj(
        "spark.executor.instances" -> Json.fromString("2"),
        "runMode" -> Json.fromString("cluster")
      ))
    )
    val service = new StubDeploymentConfigService(
      createResult = IO.pure(DeploymentConfigResponse(config)),
      createLatestResult = IO.raiseError(new IllegalStateException("latest create should not be called")),
      patchResult = IO.raiseError(new IllegalStateException("patch should not be called")),
      patchLatestResult = IO.raiseError(new IllegalStateException("latest patch should not be called"))
    )

    val request = Request[IO](
      method = POST,
      uri = uri"/api/v1/jobs/66666666-6666-6666-6666-666666666666/deployments/77777777-7777-7777-7777-777777777777/configs"
    ).withEntity(
      CreateDeploymentConfigRequest(
        mainClass = "com.example.Main",
        jarFile = Some("s3://bucket/app.jar"),
        extraJars = Some("s3://bucket/lib.jar"),
        config = Some(Json.obj(
          "spark.executor.instances" -> Json.fromString("2"),
          "runMode" -> Json.fromString("cluster")
        ))
      )
    )

    val response = DeploymentConfigRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Created
    parse(body) shouldBe Right(
      Json.obj(
        "config" -> Json.obj(
          "deploymentId" -> Json.fromString("77777777-7777-7777-7777-777777777777"),
          "mainClass" -> Json.fromString("com.example.Main"),
          "jarFile" -> Json.fromString("s3://bucket/app.jar"),
          "extraJars" -> Json.fromString("s3://bucket/lib.jar"),
          "config" -> Json.obj(
            "spark.executor.instances" -> Json.fromString("2"),
            "runMode" -> Json.fromString("cluster")
          )
        )
      )
    )
  }

  test("PATCH /api/v1/jobs/{jobId}/deployments/latest/configs returns updated config payload") {
    val deploymentId = UUID.fromString("88888888-8888-8888-8888-888888888888")
    val updatedConfig = DeploymentConfig(
      deploymentId = deploymentId,
      mainClass = "com.example.Main",
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = Some("s3://bucket/lib-v2.jar"),
      config = Some(Json.obj(
        "spark.executor.instances" -> Json.fromString("4"),
        "spark.executor.memory" -> Json.fromString("8g"),
        "runMode" -> Json.fromString("cluster")
      ))
    )
    val service = new StubDeploymentConfigService(
      createResult = IO.raiseError(new IllegalStateException("create should not be called")),
      createLatestResult = IO.raiseError(new IllegalStateException("latest create should not be called")),
      patchResult = IO.raiseError(new IllegalStateException("patch should not be called")),
      patchLatestResult = IO.pure(DeploymentConfigResponse(updatedConfig))
    )

    val request = Request[IO](
      method = PATCH,
      uri = uri"/api/v1/jobs/99999999-9999-9999-9999-999999999999/deployments/latest/configs"
    ).withEntity(
      PatchDeploymentConfigRequest(
        mainClass = None,
        jarFile = None,
        extraJars = Some("s3://bucket/lib-v2.jar"),
        config = Some(Json.obj("spark.executor.memory" -> Json.fromString("8g")))
      )
    )

    val response = DeploymentConfigRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Ok
    parse(body) shouldBe Right(
      Json.obj(
        "config" -> Json.obj(
          "deploymentId" -> Json.fromString("88888888-8888-8888-8888-888888888888"),
          "mainClass" -> Json.fromString("com.example.Main"),
          "jarFile" -> Json.fromString("s3://bucket/app.jar"),
          "extraJars" -> Json.fromString("s3://bucket/lib-v2.jar"),
          "config" -> Json.obj(
            "spark.executor.instances" -> Json.fromString("4"),
            "spark.executor.memory" -> Json.fromString("8g"),
            "runMode" -> Json.fromString("cluster")
          )
        )
      )
    )
  }

  test("PATCH /api/v1/jobs/{jobId}/deployments/{deploymentId}/configs maps missing config to 404") {
    val service = new StubDeploymentConfigService(
      createResult = IO.raiseError(new IllegalStateException("create should not be called")),
      createLatestResult = IO.raiseError(new IllegalStateException("latest create should not be called")),
      patchResult = IO.raiseError(ConfigNotFound("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")),
      patchLatestResult = IO.raiseError(new IllegalStateException("latest patch should not be called"))
    )

    val request = Request[IO](
      method = PATCH,
      uri = uri"/api/v1/jobs/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/deployments/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb/configs"
    ).withEntity(
      PatchDeploymentConfigRequest(
        mainClass = Some("com.example.Main"),
        jarFile = None,
        extraJars = None,
        config = None
      )
    )

    val response = DeploymentConfigRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.NotFound
    body shouldBe "Config not found for deployment bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
  }

  test("POST /api/v1/jobs/{jobId}/deployments/latest/configs accepts payload with only mainClass") {
    val config = DeploymentConfig(
      deploymentId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
      mainClass = "com.sokima.phoenix.framework.job.SessionizerJob",
      jarFile = None,
      extraJars = None,
      config = None
    )
    val service = new StubDeploymentConfigService(
      createResult = IO.raiseError(new IllegalStateException("create should not be called")),
      createLatestResult = IO.pure(DeploymentConfigResponse(config)),
      patchResult = IO.raiseError(new IllegalStateException("patch should not be called")),
      patchLatestResult = IO.raiseError(new IllegalStateException("latest patch should not be called"))
    )

    val request = Request[IO](
      method = POST,
      uri = uri"/api/v1/jobs/cccccccc-cccc-cccc-cccc-cccccccccccc/deployments/latest/configs"
    ).withEntity(
      Json.obj(
        "mainClass" -> Json.fromString("com.sokima.phoenix.framework.job.SessionizerJob")
      )
    )

    val response = DeploymentConfigRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Created
    parse(body) shouldBe Right(
      Json.obj(
        "config" -> Json.obj(
          "deploymentId" -> Json.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
          "mainClass" -> Json.fromString("com.sokima.phoenix.framework.job.SessionizerJob"),
          "jarFile" -> Json.Null,
          "extraJars" -> Json.Null,
          "config" -> Json.Null
        )
      )
    )
  }

  private final class StubDeploymentConfigService(
    createResult: IO[DeploymentConfigResponse],
    createLatestResult: IO[DeploymentConfigResponse],
    patchResult: IO[DeploymentConfigResponse],
    patchLatestResult: IO[DeploymentConfigResponse]
  ) extends DeploymentConfigService[IO] {

    override def create(
      jobId: UUID,
      deploymentId: UUID,
      request: CreateDeploymentConfigRequest
    ): IO[DeploymentConfigResponse] = createResult

    override def createForLatest(
      jobId: UUID,
      request: CreateDeploymentConfigRequest
    ): IO[DeploymentConfigResponse] = createLatestResult

    override def patch(
      jobId: UUID,
      deploymentId: UUID,
      request: PatchDeploymentConfigRequest
    ): IO[DeploymentConfigResponse] = patchResult

    override def patchForLatest(
      jobId: UUID,
      request: PatchDeploymentConfigRequest
    ): IO[DeploymentConfigResponse] = patchLatestResult
  }
}
