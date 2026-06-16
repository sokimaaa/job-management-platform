#!/bin/bash

set -euo pipefail

PATH_TO_COMPOSE_FILES=local

./gradlew shadowJar

docker compose \
  -f "$PATH_TO_COMPOSE_FILES/app.yaml" \
  --env-file "$PATH_TO_COMPOSE_FILES/.env" \
  up -d --build --wait --remove-orphans
