## Why

Una auditoría encontró casos que las pruebas no cubrían: el carrito podía mostrar un precio y cobrarse otro,
editar un producto reponía unidades ya vendidas y buscar sin tildes no encontraba nada.

## What Changes

- El carrito se actualiza con el catálogo al abrirlo y antes de confirmar; si algo cambió, avisa y no compra.
- Guardar un producto que cambió desde que se leyó responde 409.
- La búsqueda por nombre ignora tildes y mayúsculas.
- Los reintentos simultáneos de un pedido devuelven el mismo pedido.
- Renovar la sesión deja de gastar el cupo de intentos de contraseña, y un fallo temporal no cierra la sesión.
- El carrito y el cierre de sesión se sincronizan entre pestañas.

## Capabilities

### New Capabilities
Ninguna.

### Modified Capabilities
- `product-catalog`: búsqueda sin tildes y edición con control de versión.
- `order-management`: reintentos simultáneos.
- `web-storefront`: carrito vigente, sesión ante fallos y varias pestañas.
- `identity-access`: límite de intentos.

## Impact

Migración `V3`. `ProductResponse` agrega `version` y `PUT /products/{id}` la acepta de forma opcional.
