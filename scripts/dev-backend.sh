#!/usr/bin/env bash
# Ejecuta el backend fuera de Docker (solo la base corre en contenedor).
# Los secretos pasan por el entorno del proceso; nunca como argumentos visibles en `ps`.
set -euo pipefail
cd "$(dirname "$0")/.."
./scripts/init-secrets.sh
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait db mail

read_secret() { cat "secrets/$1"; }
SPRING_DATASOURCE_PASSWORD="$(read_secret db_app_password)"
SPRING_FLYWAY_PASSWORD="$(read_secret db_owner_password)"
APP_KEYS_ENCRYPTION="$(read_secret data_encryption_key)"
APP_KEYS_BLINDINDEX="$(read_secret blind_index_key)"
APP_KEYS_JWTPRIVATE="$(read_secret jwt_private.pem)"
APP_KEYS_JWTPUBLIC="$(read_secret jwt_public.pem)"
APP_BOOTSTRAP_ADMINPASSWORD="$(read_secret admin_password)"
export SPRING_DATASOURCE_PASSWORD SPRING_FLYWAY_PASSWORD APP_KEYS_ENCRYPTION APP_KEYS_BLINDINDEX \
  APP_KEYS_JWTPRIVATE APP_KEYS_JWTPUBLIC APP_BOOTSTRAP_ADMINPASSWORD

export DB_URL="jdbc:postgresql://localhost:${DB_PORT:-5433}/shop" DB_OWNER=shop_owner
export FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/demo SPRING_FLYWAY_OUT_OF_ORDER=true
export ADMIN_EMAIL="${ADMIN_EMAIL:-admin@elcrack.test}" SWAGGER_ENABLED=true
export SERVER_PORT="${SERVER_PORT:-8080}"
export MAIL_PORT="${MAIL_PORT:-1025}" MAIL_AUTH=false MAIL_STARTTLS_REQUIRED=false
export PUBLIC_URL="${PUBLIC_URL:-http://localhost:5173}"

cd backend
exec ./mvnw -q spring-boot:run
