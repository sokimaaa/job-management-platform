package com.sokima.phoenix.jobdeployment.persistence.repository.postgres

import cats.effect.kernel.Sync
import cats.syntax.functor._
import com.sokima.phoenix.jobdeployment.domain.Deployment
import com.sokima.phoenix.jobdeployment.persistence.repository.DeploymentRepository
import doobie.Transactor
import doobie.implicits._
import doobie.postgres.implicits._

import java.time.{LocalDateTime, ZoneOffset}
import java.util.UUID

final case class PostgresDeploymentRepository[F[_]: Sync]()(implicit xa: Transactor[F]) extends DeploymentRepository[F] {

  override def create(deployment: Deployment): F[Deployment] =
    sql"""
      INSERT INTO deployments (id, job_id, image_link, created_at)
      VALUES (
        ${deployment.id},
        ${deployment.jobId},
        ${deployment.imageLink},
        ${LocalDateTime.ofInstant(deployment.createdAt, ZoneOffset.UTC)}
      )
    """.update.run.transact(xa).as(deployment)

  override def findByJobIdOrderedByCreatedAt(jobId: UUID): F[List[Deployment]] =
    sql"""
      SELECT id, job_id, image_link, created_at
      FROM deployments
      WHERE job_id = $jobId
      ORDER BY created_at DESC
    """.query[(UUID, UUID, String, LocalDateTime)]
      .to[List]
      .map(_.map { case (id, deploymentJobId, imageLink, createdAt) =>
        Deployment(
          id = id,
          jobId = deploymentJobId,
          imageLink = imageLink,
          createdAt = createdAt.toInstant(ZoneOffset.UTC)
        )
      })
      .transact(xa)

  override def findByIdAndJobId(deploymentId: UUID, jobId: UUID): F[Option[Deployment]] =
    sql"""
      SELECT id, job_id, image_link, created_at
      FROM deployments
      WHERE id = $deploymentId AND job_id = $jobId
    """.query[(UUID, UUID, String, LocalDateTime)]
      .option
      .map(_.map { case (id, deploymentJobId, imageLink, createdAt) =>
        Deployment(
          id = id,
          jobId = deploymentJobId,
          imageLink = imageLink,
          createdAt = createdAt.toInstant(ZoneOffset.UTC)
        )
      })
      .transact(xa)

  override def findLatestByJobId(jobId: UUID): F[Option[Deployment]] =
    sql"""
      SELECT id, job_id, image_link, created_at
      FROM deployments
      WHERE job_id = $jobId
      ORDER BY created_at DESC
      LIMIT 1
    """.query[(UUID, UUID, String, LocalDateTime)]
      .option
      .map(_.map { case (id, deploymentJobId, imageLink, createdAt) =>
        Deployment(
          id = id,
          jobId = deploymentJobId,
          imageLink = imageLink,
          createdAt = createdAt.toInstant(ZoneOffset.UTC)
        )
      })
      .transact(xa)

  override def existsByJobId(jobId: UUID): F[Boolean] =
    sql"""
      SELECT EXISTS(
        SELECT 1
        FROM deployments
        WHERE job_id = $jobId
      )
    """.query[Boolean].unique.transact(xa)
}

object PostgresDeploymentRepository {

  def make[F[_]: Sync](implicit xa: Transactor[F]): PostgresDeploymentRepository[F] =
    new PostgresDeploymentRepository[F]
}
