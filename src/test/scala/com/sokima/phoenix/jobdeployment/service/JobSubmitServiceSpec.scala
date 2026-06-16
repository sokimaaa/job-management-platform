package com.sokima.phoenix.jobdeployment.service

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.api.response.error.SubmitValidationFailed
import com.sokima.phoenix.jobdeployment.client.jobsubmit.{JobSubmitClient, JobSubmitClientResponse}
import com.sokima.phoenix.jobdeployment.config.{AppConfig, JobSubmitConfig, PostgresConfig, ServerConfig}
import com.sokima.phoenix.jobdeployment.domain.{Deployment, DeploymentConfig}
import com.sokima.phoenix.jobdeployment.persistence.repository.{DeploymentConfigRepository, DeploymentRepository}
import com.sokima.phoenix.jobdeployment.service.response.JobSubmitOutcome
import io.circe.Json
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.time.Instant
import java.util.UUID
import scala.concurrent.duration.DurationInt

class JobSubmitServiceSpec extends AnyFunSuite with Matchers {

  private implicit val appConfig: AppConfig = AppConfig(
    server = ServerConfig("localhost", 8080),
    postgres = PostgresConfig("org.postgresql.Driver", "jdbc:postgresql://localhost/test", "test", "test", 4),
    jobSubmit = JobSubmitConfig("http://localhost:8081", 1.second)
  )

  test("dryRun resolves missing fields from latest deployment config") {
    val jobId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val deploymentId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(
        Some(
          Deployment(
            id = deploymentId,
            jobId = jobId,
            imageLink = "registry.example.com/job:2.0.0",
            createdAt = Instant.parse("2026-01-02T00:00:00Z")
          )
        )
      ),
      new StubDeploymentConfigRepository(
        Some(
          DeploymentConfig(
            deploymentId = deploymentId,
            mainClass = "com.example.Main",
            jarFile = Some("s3://bucket/app.jar"),
            extraJars = None,
            config = Some(Json.obj(
              "kind" -> Json.fromString("clickstream"),
              "application" -> Json.fromString("web")
            ))
          )
        )
      ),
      new StubJobSubmitClient,
    )

    val response = service.prepareJobSubmitBody(jobId, JobSubmitBody.empty).unsafeRunSync()

    response.mainClass shouldBe Some("com.example.Main")
    response.containerImage shouldBe Some("registry.example.com/job:2.0.0")
    response.jarFile shouldBe Some("s3://bucket/app.jar")
    response.params shouldBe Some(
      Json.obj(
        "kind" -> Json.fromString("clickstream"),
        "application" -> Json.fromString("web")
      )
    )
  }

  test("prepareJobSubmitBody rejects unresolved required fields") {
    val jobId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(None),
      new StubDeploymentConfigRepository(None),
      new StubJobSubmitClient,
    )

    val error = intercept[SubmitValidationFailed[JobSubmitBody]] {
      service.prepareJobSubmitBody(jobId, JobSubmitBody.empty).unsafeRunSync()
    }

    error.getMessage shouldBe "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
  }

  test("prepareJobSubmitBody falls back to latest job config when latest deployment has no config") {
    val jobId = UUID.fromString("99999999-9999-9999-9999-999999999999")
    val deploymentId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val previousDeploymentId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(
        Some(
          Deployment(
            id = deploymentId,
            jobId = jobId,
            imageLink = "registry.example.com/job:latest",
            createdAt = Instant.parse("2026-01-04T00:00:00Z")
          )
        )
      ),
      new StubDeploymentConfigRepository(
        config = None,
        latestConfig = Some(
          DeploymentConfig(
            deploymentId = previousDeploymentId,
            mainClass = "com.example.PreviousMain",
            jarFile = Some("s3://bucket/previous.jar"),
            extraJars = None,
            config = Some(Json.obj(
              "spark" -> Json.obj(
                "master" -> Json.fromString("local"),
                "executorMemory" -> Json.fromString("2g")
              )
            ))
          )
        )
      ),
      new StubJobSubmitClient,
    )

    val response = service.prepareJobSubmitBody(jobId, JobSubmitBody.empty).unsafeRunSync()

    response shouldBe JobSubmitBody(
      mainClass = Some("com.example.PreviousMain"),
      containerImage = Some("registry.example.com/job:latest"),
      jarFile = Some("s3://bucket/previous.jar"),
      extraJars = None,
      params = Some(
        Json.obj(
          "spark" -> Json.obj(
            "master" -> Json.fromString("local"),
            "executorMemory" -> Json.fromString("2g")
          )
        )
      )
    )
  }

  test("prepareJobSubmitBody merges latest config params with request params giving request params priority") {
    val jobId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")
    val deploymentId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd")
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(
        Some(
          Deployment(
            id = deploymentId,
            jobId = jobId,
            imageLink = "registry.example.com/job:merge",
            createdAt = Instant.parse("2026-01-05T00:00:00Z")
          )
        )
      ),
      new StubDeploymentConfigRepository(
        Some(
          DeploymentConfig(
            deploymentId = deploymentId,
            mainClass = "com.example.MergeMain",
            jarFile = Some("s3://bucket/merge.jar"),
            extraJars = None,
            config = Some(Json.obj(
              "configOnly" -> Json.fromString("from-config"),
              "shared" -> Json.fromString("from-config")
            ))
          )
        )
      ),
      new StubJobSubmitClient,
    )
    val requestBody = JobSubmitBody(
      mainClass = None,
      containerImage = None,
      jarFile = None,
      extraJars = None,
      params = Some(Json.obj(
        "requestOnly" -> Json.fromString("from-request"),
        "shared" -> Json.fromString("from-request")
      ))
    )

    val response = service.prepareJobSubmitBody(jobId, requestBody).unsafeRunSync()

    response.params shouldBe Some(
      Json.obj(
        "configOnly" -> Json.fromString("from-config"),
        "requestOnly" -> Json.fromString("from-request"),
        "shared" -> Json.fromString("from-request")
      )
    )
  }

  test("submitJob returns completed when client responds before timeout") {
    val jobId = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val client = new StubJobSubmitClient(response = IO.pure(JobSubmitClientResponse("submitted-job-id")))
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(None),
      new StubDeploymentConfigRepository(None),
      client,
    )

    val outcome = service.submitJob(jobId, validSubmitBody).unsafeRunSync()

    outcome shouldBe JobSubmitOutcome.Completed(JobSubmitClientResponse("submitted-job-id"))
    client.receivedBody shouldBe Some(validSubmitBody)
  }

  test("submitJob submits resolved body from latest deployment config") {
    val jobId = UUID.fromString("55555555-5555-5555-5555-555555555555")
    val deploymentId = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val deployment = Deployment(
      id = deploymentId,
      jobId = jobId,
      imageLink = "registry.example.com/job:3.0.0",
      createdAt = Instant.parse("2026-01-03T00:00:00Z")
    )
    val config = DeploymentConfig(
      deploymentId = deploymentId,
      mainClass = "com.example.ResolvedMain",
      jarFile = Some("s3://bucket/resolved.jar"),
      extraJars = Some("s3://bucket/resolved-lib.jar"),
      config = Some(Json.obj("mode" -> Json.fromString("resolved")))
    )
    val client = new StubJobSubmitClient
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(Some(deployment)),
      new StubDeploymentConfigRepository(Some(config)),
      client,
    )

    service.submitJob(jobId, JobSubmitBody.empty).unsafeRunSync()

    client.receivedBody shouldBe Some(
      JobSubmitBody(
        mainClass = Some("com.example.ResolvedMain"),
        containerImage = Some("registry.example.com/job:3.0.0"),
        jarFile = Some("s3://bucket/resolved.jar"),
        extraJars = Some("s3://bucket/resolved-lib.jar"),
        params = Some(Json.obj("mode" -> Json.fromString("resolved")))
      )
    )
  }

  test("submitJob returns accepted when client is still running after fail-fast timeout") {
    val jobId = UUID.fromString("77777777-7777-7777-7777-777777777777")
    val client = new StubJobSubmitClient(response = IO.sleep(2.seconds).as(JobSubmitClientResponse("late-job-id")))
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(None),
      new StubDeploymentConfigRepository(None),
      client,
    )

    val outcome = service.submitJob(jobId, validSubmitBody).unsafeRunSync()

    outcome shouldBe JobSubmitOutcome.Accepted
  }

  test("submitJob returns not accepted with validation errors") {
    val jobId = UUID.fromString("88888888-8888-8888-8888-888888888888")
    val service = JobSubmitService.make[IO](
      new StubDeploymentRepository(None),
      new StubDeploymentConfigRepository(None),
      new StubJobSubmitClient,
    )

    val outcome = service.submitJob(jobId, JobSubmitBody.empty).unsafeRunSync()

    outcome shouldBe JobSubmitOutcome.NotAccepted(
      "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
    )
  }

  private val validSubmitBody: JobSubmitBody = JobSubmitBody(
    mainClass = Some("com.example.Main"),
    containerImage = Some("registry.example.com/job:1.0.0"),
    jarFile = Some("s3://bucket/app.jar"),
    extraJars = None,
    params = Some(Json.obj("kind" -> Json.fromString("clickstream")))
  )

  private final class StubDeploymentRepository(latestDeployment: Option[Deployment]) extends DeploymentRepository[IO] {

    override def create(deployment: Deployment): IO[Deployment] = IO.pure(deployment)

    override def findByJobIdOrderedByCreatedAt(jobId: UUID): IO[List[Deployment]] = IO.pure(Nil)

    override def findByIdAndJobId(deploymentId: UUID, jobId: UUID): IO[Option[Deployment]] = IO.pure(None)

    override def findLatestByJobId(jobId: UUID): IO[Option[Deployment]] = IO.pure(latestDeployment)

    override def existsByJobId(jobId: UUID): IO[Boolean] = IO.pure(latestDeployment.exists(_.jobId == jobId))
  }

  private final class StubDeploymentConfigRepository(
      config: Option[DeploymentConfig],
      latestConfig: Option[DeploymentConfig] = None
  ) extends DeploymentConfigRepository[IO] {

    override def create(config: DeploymentConfig): IO[DeploymentConfig] = IO.pure(config)

    override def update(config: DeploymentConfig): IO[DeploymentConfig] = IO.pure(config)

    override def findByDeploymentId(deploymentId: UUID): IO[Option[DeploymentConfig]] =
      IO.pure(config.filter(_.deploymentId == deploymentId))

    override def findLatestByJobId(jobId: UUID): IO[Option[DeploymentConfig]] = IO.pure(latestConfig.orElse(config))

    override def existsByJobId(jobId: UUID): IO[Boolean] = IO.pure(config.nonEmpty)
  }

  private final class StubJobSubmitClient(
    response: IO[JobSubmitClientResponse] = IO.pure(JobSubmitClientResponse("submitted-job-id"))
  ) extends JobSubmitClient[IO] {

    var receivedBody: Option[JobSubmitBody] = None

    override def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): IO[JobSubmitClientResponse] = {
      receivedBody = Some(jobSubmitBody)
      response
    }
  }
}
