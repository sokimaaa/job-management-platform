package com.sokima.phoenix.jobdeployment.infra

import cats.effect.kernel.{Async, Resource, Sync}
import com.sokima.phoenix.jobdeployment.config.PostgresConfig
import com.zaxxer.hikari.HikariConfig
import doobie.hikari.HikariTransactor
import org.flywaydb.core.Flyway

object PostgresDatabase {

  def makeTransactor[F[_]: Async](config: PostgresConfig): Resource[F, HikariTransactor[F]] =
    for {
      transactor <- HikariTransactor.fromHikariConfig[F](hikariConfig(config))
      _ <- Resource.eval(runMigrations(transactor))
    } yield transactor

  private def runMigrations[F[_]: Sync](transactor: HikariTransactor[F]): F[Unit] =
    transactor.configure { dataSource =>
      Sync[F].blocking {
        Flyway.configure()
          .dataSource(dataSource)
          .load()
          .migrate()
      }
    }

  private def hikariConfig(config: PostgresConfig): HikariConfig = {
    val hikariConfig = new HikariConfig()
    hikariConfig.setDriverClassName(config.driver)
    hikariConfig.setJdbcUrl(config.url)
    hikariConfig.setUsername(config.user)
    hikariConfig.setPassword(config.password)
    hikariConfig.setMaximumPoolSize(config.poolSize)
    hikariConfig
  }
}
