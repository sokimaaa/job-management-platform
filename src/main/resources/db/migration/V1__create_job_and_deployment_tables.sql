CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    name VARCHAR(255) UNIQUE NOT NULL,
    framework VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE deployments (
    id UUID PRIMARY KEY,
    job_id UUID NOT NULL,
    image_link TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_deployments_job
        FOREIGN KEY (job_id)
        REFERENCES jobs (id)
);
