#!/bin/bash
# Local development setup.
# Configuration is read from environment variables at runtime; nothing is written
# into tracked files. Export these (or put them in an untracked .env) before running:
#
#   export POSTGRES_HOST=localhost
#   export POSTGRES_PORT=5432
#   export POSTGRES_DATABASE=platform_training
#   export POSTGRES_USERNAME=platform_training
#   export POSTGRES_PASSWORD=change-me
#   export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"   # optional, >= 64 bytes recommended
#   export CORS_ALLOWED_ORIGINS="http://localhost:*"              # optional, comma separated
#
# The schema and seed data live in the platform-training-postgres repository.
# Then build and run:
#
#   gradle bootJar && java -jar build/libs/platform-training-1.0.0.jar
#
# Smoke test against a running instance:
#
#   BASE_URL=http://localhost:8082/app-project ./scripts/smoke-test.sh

missing=0
for var in POSTGRES_HOST POSTGRES_PORT POSTGRES_DATABASE POSTGRES_USERNAME POSTGRES_PASSWORD; do
  if [ -z "${!var}" ]; then
    echo "Missing environment variable: $var"
    missing=1
  fi
done
[ "$missing" -eq 0 ] && echo "Environment looks good."
exit "$missing"
