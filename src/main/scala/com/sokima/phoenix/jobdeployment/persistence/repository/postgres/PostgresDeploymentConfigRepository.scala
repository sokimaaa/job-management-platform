package com.sokima.phoenix.jobdeployment.persistence.repository.postgres

import cats.effect.kernel.Sync
import cats.syntax.functor._
import com.sokima.phoenix.jobdeployment.domain.DeploymentConfig
import com.sokima.phoenix.jobdeployment.persistence.repository.DeploymentConfigRepository
import doobie.Transactor
import doobie.implicits._
import doobie.postgres.implicits._
import doobie.postgres.circe.jsonb.implicits._

import java.util.UUID

final case class PostgresDeploymentConfigRepository[F[_]: Sync]()(implicit xa: Transactor[F])
    extends DeploymentConfigRepository[F] {

  override def create(config: DeploymentConfig): F[DeploymentConfig] =
    sql"""
      INSERT INTO configs (
        deployment_id,
        main_class,
        jar_file,
        extra_jars,
        config
      )
      VALUES (
        ${config.deploymentId},
        ${config.mainClass},
        ${config.jarFile},
        ${config.extraJars},
        ${config.config}
      )
    """.update.run.transact(xa).as(config)

  override def update(config: DeploymentConfig): F[DeploymentConfig] =
    sql"""
      UPDATE configs
      SET
        main_class = ${config.mainClass},
        jar_file = ${config.jarFile},
        extra_jars = ${config.extraJars},
        config = ${config.config}
      WHERE deployment_id = ${config.deploymentId}
    """.update.run.transact(xa).as(config)

  override def findByDeploymentId(deploymentId: UUID): F[Option[DeploymentConfig]] =
    sql"""
      SELECT deployment_id, main_class, jar_file, extra_jars, config
      FROM configs
      WHERE deployment_id = $deploymentId
    """
      .query[DeploymentConfig]
      .option
      .transact(xa)

  override def findLatestByJobId(jobId: UUID): F[Option[DeploymentConfig]] =
    sql"""
         SELECT c.deployment_id, c.main_class, c.jar_file, c.extra_jars, c.config
         FROM configs c
         INNER JOIN deployments d
         ON d.id = c.deployment_id
         WHERE d.job_id = $jobId
         ORDER BY d.created_at DESC
         LIMIT 1
      """
      .query[DeploymentConfig]
      .option
      .transact(xa)

  override def existsByJobId(jobId: UUID): F[Boolean] =
    sql"""
      SELECT EXISTS(
        SELECT 1
        FROM configs c
        INNER JOIN deployments d ON d.id = c.deployment_id
        WHERE d.job_id = $jobId
      )
    """.query[Boolean].unique.transact(xa)
}

object PostgresDeploymentConfigRepository {

  def make[F[_]: Sync](implicit xa: Transactor[F]): PostgresDeploymentConfigRepository[F] =
    new PostgresDeploymentConfigRepository[F]
}
