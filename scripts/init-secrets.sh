#!/usr/bin/env bash
# Genera secretos locales únicos. No imprime valores ni sobrescribe los existentes.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
mkdir -p secrets

create() { # create <archivo> <comando...>
  local file="secrets/$1"; shift
  if [ -s "$file" ]; then echo "  = $file (ya existe)"; return; fi
  "$@" >"$file"
  # Docker Compose monta estos archivos y el contenedor corre con otro UID; en el host
  # los protege el directorio, que es 0700.
  chmod 644 "$file"
  echo "  + $file"
}
hex() { openssl rand -hex "$1" | tr -d '\n'; }
b64key() { openssl rand -base64 32 | tr -d '\n'; }
ec_private() { openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 -pkeyopt ec_param_enc:named_curve; }
ec_public() { openssl pkey -in secrets/jwt_private.pem -pubout; }

echo "Secretos locales:"
create db_owner_password hex 24
create db_app_password hex 24
create jwt_private.pem ec_private
create jwt_public.pem ec_public
create data_encryption_key b64key
create blind_index_key b64key
create admin_password hex 12

if [ -d .git ] && [ -z "$(git config --local core.hooksPath || true)" ]; then
  git config --local core.hooksPath .githooks
  echo "Hooks de Git activados (.githooks)."
fi
