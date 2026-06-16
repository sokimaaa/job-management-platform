# job-deployment-service

## Overview

**Job Deployment Service** is a web service that provides a REST API to register and manage data processing job
deployments.

The main goal is to maintain a mapping between:

* **Data processing jobs**
* **Deployment instances**
* **Docker images**

This service is designed to be **extensible**, allowing support for additional frameworks (e.g. Flink) and future API
expansion.

---

## Key Features

* REST API for managing job deployments
* Mapping between jobs and Docker images
* PostgreSQL as persistent storage
* Functional programming stack (Cats Effect + http4s)
* Config-driven application (`.conf`)
* Kubernetes-ready deployment
* Unit tests for API endpoints
* Extensible architecture for future frameworks and features

---

## Tech Stack

| Component       | Technology        |
|-----------------|-------------------|
| Language        | Scala 2.13.x      |
| Build Tool      | Gradle 9.x        |
| Runtime         | JDK 17            |
| HTTP Layer      | http4s 0.23.x     |
| FP Runtime      | Cats Effect 3.5.x |
| Database        | PostgreSQL        |
| Testing         | ScalaTest 3.2.x   |
| Deployment      | Kubernetes        |

---

## Build And Publish Image

Use `buildImageWithBuildx` to build and push the service image to ECR:

```bash
./gradlew clean buildImageWithBuildx \
  -Paws_account=<aws-account-id> \
  -Paws_region=<aws-region> \
  -PminorVersion=<image-tag>
```

Expected inputs:

* `aws_account` - target AWS account id
* `aws_region` - target ECR region
* `minorVersion` - image tag to publish

Prerequisites:

* AWS/ECR login is already done
* Docker is running
* `docker buildx` is available

Published image format:

```text
<aws-account-id>.dkr.ecr.<aws-region>.amazonaws.com/phoenix/job-deployment-service:<image-tag>
```

## Local Docker Compose

Start the required job-submit-service port-forward:

```bash
kubectl --namespace phoenix port-forward service/job-submit-service 8081:8080
```

Start local compose:

```bash
./start-local-dependencies.sh
```

This runs Docker Compose with [local/app.yaml](./local/app.yaml) and starts:

* PostgreSQL
* `job-deployment-service`, built from [Dockerfile](./Dockerfile)
