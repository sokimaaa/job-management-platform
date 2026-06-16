package com.sokima.phoenix.jobdeployment.api

import cats.effect.kernel.Async
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.{CreateJobRequest, GetJobRequest}
import com.sokima.phoenix.jobdeployment.service.JobService
import org.http4s.HttpRoutes
import org.http4s.circe.CirceEntityCodec.{circeEntityDecoder, circeEntityEncoder}
import org.http4s.dsl.Http4sDsl

case class JobRoutes[F[_]: Async](jobService: JobService[F]) extends Http4sDsl[F] {

  val routes: HttpRoutes[F] = HttpRoutes.of[F] {
    case GET -> Root / "api" / "v1" / "jobs" / UUIDVar(jobId) =>
      jobService.get(GetJobRequest(jobId)).flatMap(_.fold(NotFound())(Ok(_)))

    case req @ POST -> Root / "api" / "v1" / "jobs" =>
      req.as[CreateJobRequest].flatMap(jobService.create).flatMap(Created(_))
  }
}
