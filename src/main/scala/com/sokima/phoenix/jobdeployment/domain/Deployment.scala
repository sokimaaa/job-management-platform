package com.sokima.phoenix.jobdeployment.domain

import io.circe.generic.semiauto.deriveEncoder
import io.circe.Encoder

import java.time.Instant
import java.util.UUID

final case class Deployment
  (
    id: UUID,
    jobId: UUID,
    imageLink: String,
    createdAt: Instant
  )

object Deployment {

  implicit val encoder: Encoder[Deployment] = deriveEncoder[Deployment]
}
