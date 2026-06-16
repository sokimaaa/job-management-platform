package com.sokima.phoenix.jobdeployment.api

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.service.JobSubmitService
import com.sokima.phoenix.jobdeployment.service.response.JobSubmitOutcome
import io.circe.Json
import io.circe.parser.parse
import org.http4s.Method.POST
import org.http4s.circe.CirceEntityCodec.circeEntityEncoder
import org.http4s.implicits._
import org.http4s.{Request, Status}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.util.UUID

class JobSubmitRoutesSpec extends AnyFunSuite with Matchers {

  test("POST /api/v1/jobs/{jobId}/submit returns 501 when body is valid but submit is not implemented") {
    val body = JobSubmitBody(
      mainClass = Some("com.example.Main"),
      containerImage = Some("registry.example.com/job:1.0.0"),
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = None,
      params = Some(Json.obj("kind" -> Json.fromString("clickstream")))
    )
    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs/cccccccc-cccc-cccc-cccc-cccccccccccc/submit")
      .withEntity(body)

    val response = JobSubmitRoutes[IO](
      new StubJobSubmitService(
        preparedBody = body,
        submitResult = IO.raiseError(com.sokima.phoenix.jobdeployment.api.response.error.SubmitNotImplemented)
      )
    ).routes.orNotFound.run(request).unsafeRunSync()

    response.status shouldBe Status.NotImplemented
  }

  test("POST /api/v1/jobs/{jobId}/submit returns 422 when resolved body is incomplete") {
    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs/cccccccc-cccc-cccc-cccc-cccccccccccc/submit")
      .withEntity(JobSubmitBody.empty)

    val response = JobSubmitRoutes[IO](
      new StubJobSubmitService(
        preparedBody = JobSubmitBody.empty,
        submitResult = IO.raiseError(com.sokima.phoenix.jobdeployment.api.response.error.SubmitValidationFailed(
          JobSubmitBody.empty,
          "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
        ))
      )
    ).routes.orNotFound.run(request).unsafeRunSync()
    val responseBody = response.as[String].unsafeRunSync()

    response.status shouldBe Status.UnprocessableEntity
    responseBody shouldBe "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
  }

  test("POST /api/v1/jobs/{jobId}/submit/dry returns dry-run body from explicit request") {
    val body = JobSubmitBody(
      mainClass = Some("com.example.Main"),
      containerImage = Some("registry.example.com/job:1.0.0"),
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = None,
      params = Some(Json.obj("kind" -> Json.fromString("clickstream")))
    )
    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs/cccccccc-cccc-cccc-cccc-cccccccccccc/submit/dry")
      .withEntity(body)

    val response = JobSubmitRoutes[IO](
      new StubJobSubmitService(
        preparedBody = body,
        submitResult = IO.raiseError(new IllegalStateException("submit should not be called"))
      )
    ).routes.orNotFound.run(request).unsafeRunSync()
    val responseBody = response.as[String].unsafeRunSync()

    response.status shouldBe Status.Ok
    parse(responseBody) shouldBe Right(
      Json.obj(
        "body" -> Json.obj(
          "mainClass" -> Json.fromString("com.example.Main"),
          "containerImage" -> Json.fromString("registry.example.com/job:1.0.0"),
          "jarFile" -> Json.fromString("s3://bucket/app.jar"),
          "extraJars" -> Json.Null,
          "params" -> Json.obj("kind" -> Json.fromString("clickstream"))
        )
      )
    )
  }

  test("POST /api/v1/jobs/{jobId}/submit/dry returns 422 when resolved body is incomplete") {
    val request = Request[IO](method = POST, uri = uri"/api/v1/jobs/cccccccc-cccc-cccc-cccc-cccccccccccc/submit/dry")
      .withEntity(JobSubmitBody.empty)

    val response = JobSubmitRoutes[IO](
      new StubJobSubmitService(
        preparedBody = JobSubmitBody.empty,
        submitResult = IO.raiseError(new IllegalStateException("submit should not be called")),
        prepareResult = Some(IO.raiseError(com.sokima.phoenix.jobdeployment.api.response.error.SubmitValidationFailed(
          JobSubmitBody.empty,
          "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
        )))
      )
    ).routes.orNotFound.run(request).unsafeRunSync()
    val responseBody = response.as[String].unsafeRunSync()

    response.status shouldBe Status.UnprocessableEntity
    parse(responseBody) shouldBe Right(
      Json.obj(
        "reason" -> Json.fromString(
          "Missing required field: mainClass; Missing required field: containerImage; Missing required field: jarFile; Missing required field: params"
        ),
        "body" -> Json.obj(
          "mainClass" -> Json.Null,
          "containerImage" -> Json.Null,
          "jarFile" -> Json.Null,
          "extraJars" -> Json.Null,
          "params" -> Json.Null
        )
      )
    )
  }

  private final class StubJobSubmitService(
    preparedBody: JobSubmitBody,
    submitResult: IO[JobSubmitOutcome],
    prepareResult: Option[IO[JobSubmitBody]] = None
  ) extends JobSubmitService[IO] {

    override def prepareJobSubmitBody(jobId: UUID, requestBody: JobSubmitBody): IO[JobSubmitBody] =
      prepareResult.getOrElse(IO.pure(preparedBody))

    override def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): IO[JobSubmitOutcome] =
      submitResult
  }
}
