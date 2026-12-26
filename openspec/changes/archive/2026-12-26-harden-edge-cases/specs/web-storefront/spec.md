## ADDED Requirements

### Requirement: Carrito vigente
La web SHALL actualizar precio y disponibilidad al abrir el carrito y antes de confirmar.

#### Scenario: Cambio de precio
- **WHEN** el precio cambió desde que se agregó el producto
- **THEN** la web avisa, muestra el total nuevo y no envía el pedido hasta que la persona confirme otra vez

#### Scenario: Producto retirado
- **WHEN** un producto del carrito ya no está disponible
- **THEN** la web lo señala y no permite confirmar hasta eliminarlo

### Requirement: Sesión coherente
La web SHALL conservar la sesión ante fallos temporales y SHALL reflejar en todas las pestañas el cierre de sesión y el carrito.

#### Scenario: Servidor no disponible al recargar
- **WHEN** no se puede renovar la sesión por un fallo temporal
- **THEN** la web ofrece reintentar en lugar de pedir la contraseña

#### Scenario: Cierre en otra pestaña
- **WHEN** la persona cierra sesión en una pestaña
- **THEN** las demás dejan de mostrarla
