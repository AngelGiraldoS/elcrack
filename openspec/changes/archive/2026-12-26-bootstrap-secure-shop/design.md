## Context

Prueba técnica con entrega en dos días. Debe poder ejecutarse con Docker y sin cuentas externas.

## Goals / Non-Goals

**Goals:** dominio aislado del framework, controles OWASP verificables con tests, arranque en dos comandos.

**Non-Goals:** microservicios, alta disponibilidad, integración con pasarelas de pago.

## Decisions

- **Monolito modular hexagonal** en vez de microservicios: tres módulos comparten transacción al crear un pedido.
- **Refresh token opaco en cookie HttpOnly y access token en memoria** en vez de JWT en localStorage: un XSS no puede extraer la sesión persistente.
- **ES256** en vez de HS256: verificar tokens no requiere la clave que los firma.
- **AES-256-GCM con índice ciego HMAC** para el correo: permite buscar por igualdad sin guardar texto plano.
- **Bloqueo pesimista ordenado** al reservar inventario: evita sobreventa e interbloqueos sin reintentos.
- **Herencia JOINED** en productos: permite NOT NULL reales por subtipo.

## Risks / Trade-offs

- [El rate limiting vive en memoria] → con varias réplicas debe pasar a Redis.
- [El registro revela si un correo existe] → se limita por IP; eliminarlo exige verificación por correo.
- [Una sola versión de clave de cifrado] → el prefijo `v1:` deja preparada la rotación.
