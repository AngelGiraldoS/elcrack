#!/usr/bin/env bash
# Mínimo privilegio: la aplicación solo hace DML; las migraciones usan el rol propietario.
set -euo pipefail
app_password="$(cat /run/secrets/db_app_password)"
psql -v ON_ERROR_STOP=1 -v pw="$app_password" --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'SQL'
CREATE ROLE shop_app LOGIN PASSWORD :'pw';
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO shop_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO shop_app;
SQL
