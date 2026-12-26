## ADDED Requirements

### Requirement: Flujo de compra
La web SHALL ofrecer registro, inicio de sesión, catálogo con filtros, detalle, carrito e historial.

#### Scenario: Compra completa
- **WHEN** una persona se registra, busca, agrega un producto y confirma
- **THEN** el pedido aparece en su historial

### Requirement: Estados visibles
La web SHALL mostrar carga, vacío y error, y SHALL validar los formularios antes de enviarlos.

#### Scenario: API no disponible
- **WHEN** falla la carga del catálogo
- **THEN** se muestra un mensaje y la opción de reintentar

### Requirement: Token fuera del almacenamiento
La web MUST mantener el access token solo en memoria.

#### Scenario: Inspección del navegador
- **WHEN** hay una sesión activa
- **THEN** localStorage y sessionStorage no contienen tokens
