package com.sokima.phoenix.jobdeployment.api.request

import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import io.circe.{Decoder, Encoder, Json}

final case class JobSubmitBody(
  mainClass: Option[String],
  containerImage: Option[String],
  jarFile: Option[String],
  extraJars: Option[String],
  params: Option[Json]
)

object JobSubmitBody {

  implicit val decoder: Decoder[JobSubmitBody] = deriveDecoder
  implicit val encoder: Encoder[JobSubmitBody] = deriveEncoder

  val empty: JobSubmitBody = JobSubmitBody(
    mainClass = None,
    containerImage = None,
    jarFile = None,
    extraJars = None,
    params = None
  )
}
