# Guía para agentes

## Seguridad (obligatorio)
- Nunca leas ni imprimas `secrets/`, `.env` ni claves. Nunca pongas un secreto en un comando.
- Nunca uses `--no-verify` ni debilites `.claude/`, `.githooks/`, `.gitleaks.toml` o los umbrales de cobertura para que algo pase.
- No envíes datos personales ni del proyecto a servicios externos.
- Las claves de prueba se generan en tiempo de ejecución; no se versionan.

## Flujo
- Un cambio de comportamiento empieza en `openspec/changes/` y se valida con `npx @fission-ai/openspec@2.4.2 validate --all --strict` (exporta `OPENSPEC_TELEMETRY=0`).
- No ejecutes `openspec init` sin `--scope project`: instala archivos globales en la carpeta personal.

## Comandos
- Backend: `cd backend && ./mvnw verify` (requiere Docker).
- Frontend: `cd frontend && npm run lint && npm run test:coverage && npm run build`.
- Todo: `docker compose up -d --build --wait` y luego `cd frontend && npm run e2e`.

## Reglas que el compilador no ve
- Toda lectura de pedidos recibe el `userId`; un pedido ajeno responde 404, no 403.
- El precio siempre sale del catálogo. No aceptes importes del cliente.
- Una migración ya publicada no se edita: agrega otra.
- El access token no se guarda en `localStorage`.
