package com.sokima.phoenix.jobdeployment.client.jobsubmit

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.client.error.ClientResponseError
import com.sokima.phoenix.jobdeployment.config.{AppConfig, JobSubmitConfig, PostgresConfig, ServerConfig}
import io.circe.Json
import org.http4s.Method.POST
import org.http4s.circe.CirceEntityCodec.{circeEntityDecoder, circeEntityEncoder}
import org.http4s.client.Client
import org.http4s.dsl.io._
import org.http4s.implicits._
import org.http4s.{EntityEncoder, HttpApp, Request, Response, Status}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

import java.util.UUID
import scala.concurrent.duration.DurationInt

class HttpJobSubmitClientSpec extends AnyFunSuite with Matchers {

  private implicit val appConfig: AppConfig = AppConfig(
    server = ServerConfig("localhost", 8080),
    postgres = PostgresConfig("org.postgresql.Driver", "jdbc:postgresql://localhost/test", "test", "test", 4),
    jobSubmit = JobSubmitConfig("http://job-submit.test", 1.second)
  )

  test("submitJob posts submit body to configured spark jobs endpoint and parses response") {
    val jobId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val submitBody = JobSubmitBody(
      mainClass = Some("com.example.Main"),
      containerImage = Some("registry.example.com/job:1.0.0"),
      jarFile = Some("s3://bucket/app.jar"),
      extraJars = None,
      params = Some(Json.obj("kind" -> Json.fromString("clickstream")))
    )
    var capturedRequest: Option[Request[IO]] = None
    var capturedBody: Option[JobSubmitBody] = None

    val httpApp = HttpApp[IO] { request =>
      for {
        body <- request.as[JobSubmitBody]
        _ <- IO {
          capturedRequest = Some(request)
          capturedBody = Some(body)
        }
        response <- Ok(Json.obj("JobSubmitSuccessResponse" -> Json.obj("jobId" -> Json.fromString("spark-job-id"))))
      } yield response
    }
    val submitClient = HttpJobSubmitClient[IO](Client.fromHttpApp(httpApp))

    val response = submitClient.submitJob(jobId, submitBody).unsafeRunSync()

    response shouldBe JobSubmitClientResponse("spark-job-id")
    capturedRequest.map(_.method) shouldBe Some(POST)
    capturedRequest.map(_.uri) shouldBe Some(uri"http://job-submit.test/api/v1/spark/jobs/11111111-1111-1111-1111-111111111111")
    capturedBody shouldBe Some(submitBody)
  }

  test("submitJob raises client response error for non-success status") {
    val jobId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val httpApp = HttpApp[IO] { _ =>
      IO.pure(Response[IO](Status.BadGateway).withEntity("downstream failed")(EntityEncoder.stringEncoder[IO]))
    }
    val submitClient = HttpJobSubmitClient[IO](Client.fromHttpApp(httpApp))

    val error = intercept[ClientResponseError] {
      submitClient.submitJob(jobId, validSubmitBody).unsafeRunSync()
    }

    error.serviceName shouldBe "JobSubmitService"
    error.statusCode shouldBe Status.BadGateway.code
    error.responseBody shouldBe "downstream failed"
  }

  private val validSubmitBody: JobSubmitBody = JobSubmitBody(
    mainClass = Some("com.example.Main"),
    containerImage = Some("registry.example.com/job:1.0.0"),
    jarFile = Some("s3://bucket/app.jar"),
    extraJars = None,
    params = Some(Json.obj("kind" -> Json.fromString("clickstream")))
  )
}
