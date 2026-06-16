package com.sokima.phoenix.jobdeployment.api.response.error

import cats.effect.kernel.Async
import com.sokima.phoenix.jobdeployment.client.error.{
  ClientResponseError,
  ClientTransportError
}
import org.http4s.dsl.Http4sDsl
import org.http4s.{MessageFailure, Response, Status}

trait ApiErrorHandling[F[_]] extends Http4sDsl[F] {

  protected def handleApiError(throwable: Throwable)(implicit F: Async[F]): F[Response[F]] =
    throwable match {
      case error: DeploymentNotFound           => NotFound(error.getMessage)
      case error: LatestDeploymentNotFound     => NotFound(error.getMessage)
      case error: ConfigNotFound               => NotFound(error.getMessage)
      case error: ConfigAlreadyExists          => Conflict(error.getMessage)
      case EmptyConfigPatch                    => BadRequest(EmptyConfigPatch.getMessage)
      case error: SubmitConfigNotFound         => BadRequest(error.getMessage)
      case error: SubmitValidationFailed[_]    => UnprocessableEntity(error.getMessage)
      case SubmitNotImplemented                => NotImplemented(SubmitNotImplemented.getMessage)
      case error: ClientResponseError          => statusResponse(error.statusCode, error.responseBody)
      case error: ClientTransportError         => BadGateway(error.getMessage)
      case error: DownstreamClientFailed       => statusResponse(error.statusCode, error.responseBody)
      case error: DownstreamServiceUnavailable => BadGateway(error.getMessage)
      case error: MessageFailure               => BadRequest(error.message)
      case other                               => F.raiseError(other)
    }

  private def statusResponse(statusCode: Int, body: String)(implicit F: Async[F]): F[Response[F]] =
    Status.fromInt(statusCode) match {
      case Right(status) => F.pure(Response[F](status = status).withEntity(body))
      case Left(_)       => InternalServerError(body)
    }
}
