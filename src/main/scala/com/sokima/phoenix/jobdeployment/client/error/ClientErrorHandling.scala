package com.sokima.phoenix.jobdeployment.client.error

import cats.effect.kernel.Sync
import cats.syntax.all._
import org.http4s.client.Client
import org.http4s.{Request, Response}

trait ClientErrorHandling[F[_]] {

  protected def executeRequest[A](
      client: Client[F],
      serviceName: String,
      request: Request[F]
  )(
      handleSuccess: Response[F] => F[A]
  )(implicit F: Sync[F]): F[A] =
    client
      .run(request)
      .use { response =>
        if (response.status.isSuccess) {
          handleSuccess(response)
        } else {
          response.bodyText.compile.string.flatMap { body =>
            F.raiseError[A](ClientResponseError(serviceName, response.status.code, body))
          }
        }
      }
      .handleErrorWith {
        case error: ClientError => F.raiseError(error)
        case other              => F.raiseError(ClientTransportError(serviceName, other.getMessage))
      }
}
