package com.sokima.phoenix.jobdeployment.api

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.{CreateJobRequest, GetJobRequest}
import com.sokima.phoenix.jobdeployment.api.response.{CreateJobResponse, GetJobResponse}
import com.sokima.phoenix.jobdeployment.domain.Job
import com.sokima.phoenix.jobdeployment.service.JobService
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

class JobRoutesSpec extends AnyFunSuite with Matchers {

  test("POST /api/v1/jobs returns created job payload") {
    val job = Job(
      id = UUID.fromString("11111111-1111-1111-1111-111111111111"),
      name = "sample-job",
      framework = "spark",
      createdAt = Instant.parse("2026-01-01T00:00:00Z")
    )
    val service = new StubJobService(
      createResponse = CreateJobResponse(job),
      getResponse = None
    )

    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs")
      .withEntity(CreateJobRequest(name = "sample-job", framework = "spark"))

    val response = JobRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Created
    parse(body) shouldBe Right(
      Json.obj(
        "job" -> Json.obj(
          "id" -> Json.fromString("11111111-1111-1111-1111-111111111111"),
          "name" -> Json.fromString("sample-job"),
          "framework" -> Json.fromString("spark"),
          "createdAt" -> Json.fromString("2026-01-01T00:00:00Z")
        )
      )
    )
  }

  test("GET /api/v1/jobs/{jobId} returns job payload") {
    val jobId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val service = new StubJobService(
      createResponse = throw new IllegalStateException("create should not be called"),
      getResponse = Some(
        GetJobResponse(
          jobId = jobId,
          name = "analytics-job",
          framework = "flink",
          hasConfig = true,
          hasDeployment = true
        )
      )
    )

    val request = Request[IO](method = GET, uri = uri"/api/v1/jobs/22222222-2222-2222-2222-222222222222")

    val response = JobRoutes[IO](service).routes.orNotFound.run(request).unsafeRunSync()
    val body = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Ok
    parse(body) shouldBe Right(
      Json.obj(
        "jobId" -> Json.fromString("22222222-2222-2222-2222-222222222222"),
        "name" -> Json.fromString("analytics-job"),
        "framework" -> Json.fromString("flink"),
        "hasConfig" -> Json.True,
        "hasDeployment" -> Json.True
      )
    )
  }

  private final class StubJobService(
    createResponse: => CreateJobResponse,
    getResponse: Option[GetJobResponse]
  ) extends JobService[IO] {

    override def create(request: CreateJobRequest): IO[CreateJobResponse] = IO.pure(createResponse)

    override def get(request: GetJobRequest): IO[Option[GetJobResponse]] = IO.pure(getResponse)
  }
}
