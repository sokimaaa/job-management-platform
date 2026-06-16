package com.sokima.phoenix.jobdeployment.persistence.repository

import com.sokima.phoenix.jobdeployment.domain.Deployment

import java.util.UUID

trait DeploymentRepository[F[_]] {

  def create(deployment: Deployment): F[Deployment]

  def findByJobIdOrderedByCreatedAt(jobId: UUID): F[List[Deployment]]

  def findByIdAndJobId(deploymentId: UUID, jobId: UUID): F[Option[Deployment]]

  def findLatestByJobId(jobId: UUID): F[Option[Deployment]]

  def existsByJobId(jobId: UUID): F[Boolean]
}
