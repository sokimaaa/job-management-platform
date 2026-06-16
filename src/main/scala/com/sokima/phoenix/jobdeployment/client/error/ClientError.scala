package com.sokima.phoenix.jobdeployment.client.error

sealed abstract class ClientError(message: String) extends RuntimeException(message)

final case class ClientTransportError(serviceName: String, details: String)
    extends ClientError(s"$serviceName transport error: $details")

final case class ClientResponseError(serviceName: String, statusCode: Int, responseBody: String)
    extends ClientError(s"$serviceName responded with HTTP $statusCode")
