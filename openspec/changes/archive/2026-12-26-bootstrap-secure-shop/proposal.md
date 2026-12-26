## Why

El caso pide un e-commerce full stack con usuarios, productos y pedidos. Un e-commerce maneja
credenciales, direcciones y dinero, así que la seguridad se especifica desde el inicio y no se añade al final.

## What Changes

- API REST en Java 21 y Spring Boot con arquitectura hexagonal por módulo.
- Autenticación con JWT de vida corta y refresh token rotativo.
- Cifrado en reposo de datos personales.
- Tienda web en React con catálogo, carrito, historial y administración de productos.
- Controles para que ni las personas ni los agentes de IA suban secretos a Git.

Fuera de alcance: pagos reales, envío de correos, recuperación de contraseña y MFA.

## Capabilities

### New Capabilities
- `identity-access`: registro, sesión, roles y protección de credenciales.
- `product-catalog`: CRUD y búsqueda de productos físicos y digitales.
- `order-management`: creación de pedidos e historial por usuario.
- `web-storefront`: experiencia web del comprador y del administrador.
- `secure-delivery`: manejo de secretos y uso seguro de agentes de IA.

### Modified Capabilities
Ninguna.

## Impact

Proyecto nuevo: `backend/`, `frontend/`, `infra/`, `compose.yaml` y pipeline de CI.
