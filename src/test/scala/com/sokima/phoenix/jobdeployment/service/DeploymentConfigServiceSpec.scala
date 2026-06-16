package com.sokima.phoenix.jobdeployment.service

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.PatchDeploymentConfigRequest
import com.sokima.phoenix.jobdeployment.api.response.error.EmptyConfigPatch
import com.sokima.phoenix.jobdeployment.domain.{Deployment, DeploymentConfig}
import com.sokima.phoenix.jobdeployment.persistence.repository.{DeploymentConfigRepository, DeploymentRepository}
import io.circe.Json
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.time.Instant
import java.util.UUID

class DeploymentConfigServiceSpec extends AnyFunSuite with Matchers {

  test("patch overrides existing config json") {
    val jobId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    val deploymentId = UUID.fromString("66666666-7777-8888-9999-000000000000")
    val deployment = Deployment(
      id = deploymentId,
      jobId = jobId,
      imageLink = "registry.example.com/job:1.0.0",
      createdAt = Instant.parse("2026-01-01T00:00:00Z")
    )
    val existingConfig = DeploymentConfig(
      deploymentId = deploymentId,
      mainClass = "com.example.Main",
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = Some("s3://bucket/lib.jar"),
      config = Some(Json.obj(
        "spark" -> Json.obj(
          "executor" -> Json.obj(
            "instances" -> Json.fromString("2")
          )
        ),
        "runMode" -> Json.fromString("cluster")
      ))
    )
    val configRepository = new InMemoryDeploymentConfigRepository(Some(existingConfig))
    val service = DeploymentConfigService.make[IO](
      new StubDeploymentRepository(Some(deployment), Some(deployment)),
      configRepository
    )

    val response = service.patch(
      jobId = jobId,
      deploymentId = deploymentId,
      request = PatchDeploymentConfigRequest(
        mainClass = None,
        jarFile = None,
        extraJars = None,
        config = Some(
          Json.obj(
            "spark" -> Json.obj(
              "executor" -> Json.obj(
                "memory" -> Json.fromString("8g")
              )
            )
          )
        ),
      )
    ).unsafeRunSync()

    response.config.config shouldBe Some(Json.obj(
      "spark" -> Json.obj(
        "executor" -> Json.obj(
          "memory" -> Json.fromString("8g")
        )
      )
    ))
    configRepository.updatedConfig.get.config shouldBe response.config.config
  }

  test("patch rejects empty payload") {
    val service = DeploymentConfigService.make[IO](
      new StubDeploymentRepository(None, None),
      new InMemoryDeploymentConfigRepository(None)
    )

    val error = intercept[EmptyConfigPatch.type] {
      service.patch(
        jobId = UUID.randomUUID(),
        deploymentId = UUID.randomUUID(),
        request = PatchDeploymentConfigRequest(None, None, None, None)
      ).unsafeRunSync()
    }

    error.getMessage shouldBe "At least one config field must be provided for PATCH"
  }

  private final class StubDeploymentRepository(
    resolvedDeployment: Option[Deployment],
    latestDeployment: Option[Deployment]
  ) extends DeploymentRepository[IO] {

    override def create(deployment: Deployment): IO[Deployment] = IO.pure(deployment)

    override def findByJobIdOrderedByCreatedAt(jobId: UUID): IO[List[Deployment]] = IO.pure(Nil)

    override def findByIdAndJobId(deploymentId: UUID, jobId: UUID): IO[Option[Deployment]] =
      IO.pure(resolvedDeployment)

    override def findLatestByJobId(jobId: UUID): IO[Option[Deployment]] =
      IO.pure(latestDeployment)

    override def existsByJobId(jobId: UUID): IO[Boolean] =
      IO.pure(resolvedDeployment.exists(_.jobId == jobId) || latestDeployment.exists(_.jobId == jobId))
  }

  private final class InMemoryDeploymentConfigRepository(initialConfig: Option[DeploymentConfig])
      extends DeploymentConfigRepository[IO] {

    var storedConfig: Option[DeploymentConfig] = initialConfig
    var updatedConfig: Option[DeploymentConfig] = None

    override def create(config: DeploymentConfig): IO[DeploymentConfig] = {
      storedConfig = Some(config)
      IO.pure(config)
    }

    override def update(config: DeploymentConfig): IO[DeploymentConfig] = {
      storedConfig = Some(config)
      updatedConfig = Some(config)
      IO.pure(config)
    }

    override def findByDeploymentId(deploymentId: UUID): IO[Option[DeploymentConfig]] =
      IO.pure(storedConfig.filter(_.deploymentId == deploymentId))

    override def findLatestByJobId(jobId: UUID): IO[Option[DeploymentConfig]] =
      IO.pure(storedConfig)

    override def existsByJobId(jobId: UUID): IO[Boolean] =
      IO.pure(storedConfig.nonEmpty)
  }
}
