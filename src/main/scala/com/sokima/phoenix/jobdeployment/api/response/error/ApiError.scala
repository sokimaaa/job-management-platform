package com.sokima.phoenix.jobdeployment.api.response.error

sealed abstract class ApiError(message: String) extends RuntimeException(message)

final case class DeploymentNotFound(jobId: String, deploymentId: String)
    extends ApiError(s"Deployment $deploymentId not found for job $jobId")

final case class LatestDeploymentNotFound(jobId: String)
    extends ApiError(s"Latest deployment not found for job $jobId")

final case class ConfigAlreadyExists(deploymentId: String)
    extends ApiError(s"Config already exists for deployment $deploymentId")

final case class ConfigNotFound(deploymentId: String)
    extends ApiError(s"Config not found for deployment $deploymentId")

case object EmptyConfigPatch
    extends ApiError("At least one config field must be provided for PATCH")

final case class SubmitConfigNotFound(jobId: String)
    extends ApiError(
      s"Submit body was not provided and no config exists for latest deployment of job $jobId"
    )

final case class SubmitValidationFailed[B](body: B, message: String) extends ApiError(message)

final case class DownstreamClientFailed(statusCode: Int, responseBody: String)
    extends ApiError(s"Downstream service failed with HTTP $statusCode")

final case class DownstreamServiceUnavailable(message: String) extends ApiError(message)

case object SubmitNotImplemented
    extends ApiError("Real Job Submit integration is not implemented yet")
