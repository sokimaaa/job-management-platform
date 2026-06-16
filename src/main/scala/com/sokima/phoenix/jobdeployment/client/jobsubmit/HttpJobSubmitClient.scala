package com.sokima.phoenix.jobdeployment.client.jobsubmit

import cats.effect.kernel.Sync
import cats.syntax.all._
import com.sokima.phoenix.jobdeployment.api.request.JobSubmitBody
import com.sokima.phoenix.jobdeployment.client.error.ClientErrorHandling
import com.sokima.phoenix.jobdeployment.config.AppConfig
import io.circe.parser.parse
import org.http4s.Method.POST
import org.http4s.circe.CirceEntityCodec.circeEntityEncoder
import org.http4s.client.Client
import org.http4s.{Request, Uri}

import java.util.UUID

final case class HttpJobSubmitClient[F[_]: Sync](
    client: Client[F]
)(implicit
    appConfig: AppConfig
) extends JobSubmitClient[F]
    with ClientErrorHandling[F] {

  private val serviceName = "JobSubmitService"

  override def submitJob(jobId: UUID, jobSubmitBody: JobSubmitBody): F[JobSubmitClientResponse] = {
    val baseUri = Uri.unsafeFromString(appConfig.jobSubmit.baseUrl)
    val request = Request[F](
      method = POST,
      uri = baseUri / "api" / "v1" / "spark" / "jobs" / jobId.toString
    ).withEntity(jobSubmitBody)

    executeRequest(client, serviceName, request) { response =>
      response.bodyText.compile.string.flatMap { rawBody =>
        Sync[F].fromEither(parse(rawBody).flatMap(_.as[JobSubmitClientResponse]))
      }
    }
  }
}

object HttpJobSubmitClient {
  def make[F[_]: Sync](implicit client: Client[F], appConfig: AppConfig): HttpJobSubmitClient[F] =
    HttpJobSubmitClient[F](client)
}
