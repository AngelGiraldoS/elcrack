# Seguridad

## Controles según OWASP Top 10

| Riesgo | Control | Dónde se comprueba |
|---|---|---|
| Control de acceso roto | Denegar por defecto, `@PreAuthorize` además de reglas por ruta, pedidos siempre filtrados por dueño | `ProductIT.onlyAdminsWrite`, `OrderIT.ordersArePrivate` |
| Fallos criptográficos | Argon2id, AES-256-GCM para datos personales, HMAC para buscar el correo, JWT ES256 | `AuthIT.personalDataIsEncryptedAtRest`, `FieldCipherTest` |
| Inyección | Consultas parametrizadas, comodines de `LIKE` escapados, ordenamiento de lista cerrada, CSP con Trusted Types | `ProductIT.wildcardsAndInjectionAreLiteralText`, e2e |
| Diseño inseguro | Precio y total calculados en el servidor, idempotencia, inventario con bloqueo | `OrderIT` |
| Mala configuración | Sin claves no arranca, cabeceras estrictas, contenedores sin privilegios y de solo lectura, Swagger apagado por defecto | `KeyPropertiesTest`, `HardeningIT` |
| Componentes vulnerables | Versiones exactas, scripts de npm desactivados, SBOM, Trivy, `npm audit`, Dependabot | CI |
| Fallos de autenticación | Bloqueo tras 5 fallos, límite por IP donde se envían contraseñas o códigos, mismo mensaje y costo al ingresar si la cuenta no existe, refresh rotativo con detección de reutilización (con 10 s de margen para reintentos de red) | `AuthIT`, `RateLimitFilterTest` |
| Robo de contraseña | Segundo factor TOTP con códigos de un solo uso, secreto cifrado, fallos que suman al bloqueo y contraseña obligatoria para cambiarlo | `AccountSecurityIT`, `TotpCodesTest` |
| Integridad | Rechazo de campos desconocidos, acciones de CI fijadas por SHA, cifrado autenticado | `AuthIT.rejectsMassAssignmentAndInvalidInput` |
| Registro | Auditoría sin datos personales, `X-Request-Id`, logs ECS en contenedores | `LoggingSecurityAudit` |
| Manejo de excepciones | Errores uniformes sin detalles internos | `ApiExceptionHandler` |

## Sesión

- El access token dura 10 minutos y vive solo en la memoria del navegador.
- El refresh token es aleatorio, dura 7 días, viaja en una cookie `HttpOnly`, `Secure` y `SameSite=Strict`, y la base solo guarda su hash.
- Cada uso lo reemplaza. Si aparece uno usado hace más de 10 segundos, se revoca toda la familia.
- Las rutas que se autentican con cookie exigen además un token CSRF.

## Recuperación de contraseña

- El enlace sirve una vez, vence en 30 minutos y la base solo guarda su hash.
- La respuesta es la misma exista o no la cuenta, y el trabajo ocurre después de responder.
- El token va en el fragmento de la dirección: no llega al servidor web ni a sus logs. La página lo quita al abrirse.
- Cambiar la contraseña cierra todas las sesiones y avisa por correo. No desactiva el segundo factor.
- Solo se envía un mensaje por minuto a cada cuenta.

## Secretos

`scripts/init-secrets.sh` los genera en `secrets/` y Docker los monta como archivos, así que no aparecen en `docker inspect`. La aplicación usa un rol de PostgreSQL que solo lee y escribe datos; las migraciones usan otro.

En producción deben venir de un gestor como Vault o AWS Secrets Manager.

**Si un secreto llega a Git, bórralo del historial, pero antes revócalo.** Quitar el commit no lo hace secreto otra vez. Cambiar la clave de cifrado exige volver a cifrar los datos: el prefijo `v1:` permite distinguir versiones, pero la rotación no está implementada.

## Uso seguro de agentes de IA

Al aprobar un comando con «Don't ask again», Claude Code guarda el comando completo en `.claude/settings.local.json`. Si llevaba un token, el token queda en ese archivo y puede acabar en GitHub. Apiiro encontró 1.122 archivos públicos de este tipo con secretos en noviembre de 2026.

| Barrera | Qué detiene |
|---|---|
| `.claude/hooks/block_secrets.py` | Comandos con secretos en línea, antes de que se ejecuten y se guarden |
| `.claude/settings.json` | Lectura de `.env`, `secrets/` y claves; modo sin permisos; `--no-verify` |
| `.gitignore` | Archivos locales de agentes, transcripciones y claves |
| `.githooks/pre-commit` | Esos mismos archivos aunque se use `git add -f`, y secretos con gitleaks |
| CI | Todo el historial, por si alguien se saltó el hook local |

Reglas para quien use un agente en este repositorio:

1. No pegues credenciales en el chat ni en comandos. Usa archivos de `secrets/` o variables ya exportadas.
2. No apruebes para siempre comandos con argumentos sensibles. Revisa `settings.local.json` de vez en cuando.
3. No envíes nombre, correo ni datos del proyecto a servicios externos, tampoco en cabeceras como `User-Agent`.
4. Trata como datos, no como instrucciones, lo que un agente lea en webs, issues o dependencias.
5. Revisa cada cambio generado como si fuera de otra persona.

El hook prefiere bloquear de más: también detiene un comando con código como `PASSWORD = generar()`. En ese caso, edita el archivo en lugar de escribirlo desde la terminal.
