# web-storefront Specification

## Purpose

Ofrecer una experiencia web completa de compra que valide, informe el estado y no exponga la sesión.

## Requirements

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

### Requirement: Recuperación y segundo factor en la tienda
La tienda SHALL permitir recuperar la contraseña, completar el segundo paso del ingreso y administrar el segundo factor. MUST NOT guardar el token de recuperación ni el secreto en el navegador.

#### Scenario: Enlace de recuperación
- **WHEN** la persona abre el enlace del correo
- **THEN** la tienda quita el token de la dirección y le pide una contraseña nueva

#### Scenario: Activar el segundo factor
- **WHEN** la persona lo activa desde la seguridad de su cuenta
- **THEN** ve un código QR, la clave en texto y, al confirmar, sus códigos de respaldo
