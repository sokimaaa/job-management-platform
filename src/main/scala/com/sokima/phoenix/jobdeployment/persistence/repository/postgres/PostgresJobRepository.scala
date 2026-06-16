package com.sokima.phoenix.jobdeployment.persistence.repository.postgres

import cats.effect.kernel.Sync
import cats.syntax.functor._
import com.sokima.phoenix.jobdeployment.domain.Job
import com.sokima.phoenix.jobdeployment.persistence.repository.JobRepository
import doobie.Transactor
import doobie.implicits._
import doobie.postgres.implicits._

import java.time.{LocalDateTime, ZoneOffset}
import java.util.UUID

final case class PostgresJobRepository[F[_]: Sync]()(implicit xa: Transactor[F]) extends JobRepository[F] {

  override def create(job: Job): F[Job] =
    sql"""
      INSERT INTO jobs (id, name, framework, created_at)
      VALUES (${job.id}, ${job.name}, ${job.framework}, ${LocalDateTime.ofInstant(job.createdAt, ZoneOffset.UTC)})
    """.update.run.transact(xa).as(job)

  override def findById(jobId: UUID): F[Option[Job]] =
    sql"""
      SELECT id, name, framework, created_at
      FROM jobs
      WHERE id = $jobId
    """.query[(UUID, String, String, LocalDateTime)]
      .option
      .map(_.map { case (id, name, framework, createdAt) =>
        Job(
          id = id,
          name = name,
          framework = framework,
          createdAt = createdAt.toInstant(ZoneOffset.UTC)
        )
      })
      .transact(xa)
}

object PostgresJobRepository {

  def make[F[_]: Sync](implicit xa: Transactor[F]): PostgresJobRepository[F] =
    new PostgresJobRepository[F]
}
