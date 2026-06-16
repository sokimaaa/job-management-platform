package com.sokima.phoenix.jobdeployment.domain

import io.circe.generic.semiauto.deriveEncoder
import io.circe.Encoder

import java.time.Instant
import java.util.UUID

final case class Job
  (
    id: UUID,
    name: String,
    framework: String,
    createdAt: Instant
  )

object Job {

  implicit val encoder: Encoder[Job] = deriveEncoder[Job]
}
