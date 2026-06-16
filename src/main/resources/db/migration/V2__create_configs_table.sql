CREATE TABLE configs (
    deployment_id UUID PRIMARY KEY,
    main_class TEXT NOT NULL,
    jar_file TEXT NULL,
    extra_jars TEXT NULL,
    spark_config JSONB NULL,
    job_config JSONB NULL,
    CONSTRAINT fk_configs_deployment
        FOREIGN KEY (deployment_id)
        REFERENCES deployments (id)
);
