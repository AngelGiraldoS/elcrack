## MODIFIED Requirements

### Requirement: Idempotencia
El sistema SHALL exigir `Idempotency-Key` al crear un pedido.

#### Scenario: Reintento
- **WHEN** se repite la misma petición con la misma clave
- **THEN** devuelve el pedido original sin duplicarlo

#### Scenario: Reintentos simultáneos
- **WHEN** llegan a la vez varias peticiones con la misma clave por la última unidad
- **THEN** todas devuelven el mismo pedido
