## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: Edición sin pisar cambios
El sistema MUST rechazar una edición que declare una versión distinta de la guardada.

#### Scenario: Venta durante la edición
- **WHEN** se vende una unidad mientras un ADMIN tiene abierto el formulario y luego guarda
- **THEN** responde 409 y el inventario conserva el descuento
