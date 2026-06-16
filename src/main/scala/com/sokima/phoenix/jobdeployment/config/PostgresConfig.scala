package com.sokima.phoenix.jobdeployment.config

final case class PostgresConfig
  (
    driver: String,
    url: String,
    user: String,
    password: String,
    poolSize: Int
  )
