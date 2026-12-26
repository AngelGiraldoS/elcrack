## ADDED Requirements

### Requirement: Administración de productos
El sistema SHALL permitir crear, consultar, actualizar y eliminar productos, y MUST limitar la escritura al rol ADMIN.

#### Scenario: Cliente intenta escribir
- **WHEN** un CUSTOMER crea, edita o elimina un producto
- **THEN** responde 403

#### Scenario: Eliminación con historial
- **WHEN** un ADMIN elimina un producto ya vendido
- **THEN** desaparece del catálogo y los pedidos existentes se conservan

### Requirement: Búsqueda de productos
El sistema SHALL buscar por nombre, categoría y rango de precio, con paginación limitada.

#### Scenario: Filtros combinados
- **WHEN** se combinan nombre, categoría y precios
- **THEN** solo devuelve productos que cumplen todos los filtros

#### Scenario: Comodines como texto
- **WHEN** el nombre buscado contiene `%` o `_`
- **THEN** se tratan como texto literal

### Requirement: Tipos de producto
El sistema SHALL modelar productos físicos y digitales mediante herencia.

#### Scenario: Producto físico sin inventario declarado
- **WHEN** se crea un producto físico sin stock
- **THEN** responde 422
