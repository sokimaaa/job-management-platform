package com.sokima.phoenix.jobdeployment.infra

import cats.effect.kernel.{Async, Resource}
import cats.implicits.{catsSyntaxOption, toSemigroupKOps}
import com.comcast.ip4s.{Host, Port}
import com.sokima.phoenix.jobdeployment.api.{DeploymentConfigRoutes, DeploymentRoutes, JobRoutes, JobSubmitRoutes}
import com.sokima.phoenix.jobdeployment.config.AppConfig
import doobie.util.transactor.Transactor
import org.http4s.HttpApp
import org.http4s.client.Client
import org.http4s.ember.client.EmberClientBuilder
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.server.Server

object Wiring {

  def server[F[_]: Async]: Resource[F, Server] = for {
    config     <- Resource.eval(AppConfig.load[F])
    transactor <- PostgresDatabase.makeTransactor[F](config.postgres)
    httpClient <- EmberClientBuilder.default[F].build
    ctx = {
      implicit val cfg: AppConfig    = config
      implicit val xa: Transactor[F] = transactor
      implicit val client: Client[F] = httpClient
      AppContext.make[F]
    }
    server <- makeHttpServer(ctx, config)
  } yield server

  private def makeHttpServer[F[_]: Async](
      ctx: AppContext[F],
      config: AppConfig
  ): Resource[F, Server] = for {
    host <- Resource.eval(
      Host
        .fromString(config.server.host)
        .liftTo[F](new IllegalArgumentException(s"Invalid IPv4 host: ${config.server.host}"))
    )
    port <- Resource.eval(
      Port
        .fromInt(config.server.port)
        .liftTo[F](new IllegalArgumentException(s"Invalid port: ${config.server.port}"))
    )
    httpApp = {
      implicit val appConfig: AppConfig = config
      makeHttpApp(ctx)
    }
    server <- EmberServerBuilder
      .default[F]
      .withHost(host)
      .withPort(port)
      .withHttpApp(httpApp)
      .build
  } yield server

  private def makeHttpApp[F[_]: Async](
      ctx: AppContext[F]
  )(implicit
      appConfig: AppConfig
  ): HttpApp[F] = {
    val jobRoutes              = JobRoutes[F](ctx.jobService).routes
    val deploymentRoutes       = DeploymentRoutes[F](ctx.deploymentService).routes
    val deploymentConfigRoutes = DeploymentConfigRoutes[F](ctx.deploymentConfigService).routes
    val jobSubmitRoutes        = JobSubmitRoutes[F](ctx.jobSubmitService).routes

    val allRoutes = jobRoutes <+> deploymentRoutes <+> deploymentConfigRoutes <+> jobSubmitRoutes
    allRoutes.orNotFound
  }
}
