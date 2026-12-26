## ADDED Requirements

### Requirement: Recuperación y segundo factor en la tienda
La tienda SHALL permitir recuperar la contraseña, completar el segundo paso del ingreso y administrar el segundo factor. MUST NOT guardar el token de recuperación ni el secreto en el navegador.

#### Scenario: Enlace de recuperación
- **WHEN** la persona abre el enlace del correo
- **THEN** la tienda quita el token de la dirección y le pide una contraseña nueva

#### Scenario: Activar el segundo factor
- **WHEN** la persona lo activa desde la seguridad de su cuenta
- **THEN** ve un código QR, la clave en texto y, al confirmar, sus códigos de respaldo
