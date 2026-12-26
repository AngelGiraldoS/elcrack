# product-catalog Specification

## Purpose

Mantener un catálogo de productos físicos y digitales que cualquiera pueda consultar y solo la administración pueda modificar.

## Requirements

### Requirement: Administración de productos
El sistema SHALL permitir crear, consultar, actualizar y eliminar productos, y MUST limitar la escritura al rol ADMIN.

#### Scenario: Cliente intenta escribir
- **WHEN** un CUSTOMER crea, edita o elimina un producto
- **THEN** responde 403

#### Scenario: Eliminación con historial
- **WHEN** un ADMIN elimina un producto ya vendido
- **THEN** desaparece del catálogo y los pedidos existentes se conservan

### Requirement: Búsqueda de productos
El sistema SHALL buscar por nombre, categoría y rango de precio, con paginación limitada, y SHALL ignorar tildes y mayúsculas en el nombre.

#### Scenario: Filtros combinados
- **WHEN** se combinan nombre, categoría y precios
- **THEN** solo devuelve productos que cumplen todos los filtros

#### Scenario: Comodines como texto
- **WHEN** el nombre buscado contiene `%` o `_`
- **THEN** se tratan como texto literal

#### Scenario: Búsqueda sin tildes
- **WHEN** se busca "audifonos"
- **THEN** aparece "Audífonos Aurora"

#### Scenario: Valores extremos
- **WHEN** la página o el precio están fuera de rango
- **THEN** responde 400 o 422, nunca 500

### Requirement: Tipos de producto
El sistema SHALL modelar productos físicos y digitales mediante herencia.

#### Scenario: Producto físico sin inventario declarado
- **WHEN** se crea un producto físico sin stock
- **THEN** responde 422

### Requirement: Edición sin pisar cambios
El sistema MUST rechazar una edición que declare una versión distinta de la guardada.

#### Scenario: Venta durante la edición
- **WHEN** se vende una unidad mientras un ADMIN tiene abierto el formulario y luego guarda
- **THEN** responde 409 y el inventario conserva el descuento
