package com.sokima.phoenix.jobdeployment.persistence.repository

import com.sokima.phoenix.jobdeployment.domain.DeploymentConfig

import java.util.UUID

trait DeploymentConfigRepository[F[_]] {

  def create(config: DeploymentConfig): F[DeploymentConfig]

  def update(config: DeploymentConfig): F[DeploymentConfig]

  def findByDeploymentId(deploymentId: UUID): F[Option[DeploymentConfig]]

  def findLatestByJobId(jobId: UUID): F[Option[DeploymentConfig]]

  def existsByJobId(jobId: UUID): F[Boolean]
}
