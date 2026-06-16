package com.sokima.phoenix.jobdeployment.persistence.repository

import com.sokima.phoenix.jobdeployment.domain.Job

import java.util.UUID

trait JobRepository[F[_]] {

  def create(job: Job): F[Job]

  def findById(jobId: UUID): F[Option[Job]]
}
