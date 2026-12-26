# order-management Specification

## Purpose

Registrar compras sin duplicarlas ni vender más de lo disponible, y mostrar a cada persona solo su historial.

## Requirements

### Requirement: Creación de pedidos
El sistema SHALL crear pedidos con uno o más productos y MUST calcular precios y total en el servidor.

#### Scenario: Pedido válido
- **WHEN** un usuario autenticado pide productos con stock
- **THEN** responde 201, descuenta inventario y conserva nombre y precio del momento

#### Scenario: Stock insuficiente
- **WHEN** un producto no tiene unidades suficientes
- **THEN** responde 409 y no descuenta ningún producto

#### Scenario: Compras simultáneas
- **WHEN** varias compras compiten por las últimas unidades
- **THEN** nunca se vende más de lo disponible

### Requirement: Idempotencia
El sistema SHALL exigir `Idempotency-Key` al crear un pedido.

#### Scenario: Reintento
- **WHEN** se repite la misma petición con la misma clave
- **THEN** devuelve el pedido original sin duplicarlo

#### Scenario: Reintentos simultáneos
- **WHEN** llegan a la vez varias peticiones con la misma clave por la última unidad
- **THEN** todas devuelven el mismo pedido

### Requirement: Historial privado
El sistema MUST mostrar a cada usuario únicamente sus pedidos.

#### Scenario: Pedido ajeno
- **WHEN** un usuario consulta el identificador de un pedido de otra persona
- **THEN** responde 404
