## ADDED Requirements

### Requirement: Recuperación de contraseña
El sistema SHALL permitir cambiar una contraseña olvidada con un enlace enviado al correo, de un solo uso y con vencimiento de 30 minutos. MUST guardar solo el hash del token.

#### Scenario: Solicitud
- **WHEN** alguien pide recuperar un correo, exista o no la cuenta
- **THEN** responde 202 con el mismo contenido y solo envía el mensaje si la cuenta existe

#### Scenario: Solicitudes repetidas
- **WHEN** se pide otra vez para la misma cuenta antes de un minuto
- **THEN** no se envía otro mensaje

#### Scenario: Cambio válido
- **WHEN** se usa un enlace vigente con una contraseña aceptable
- **THEN** la contraseña cambia, todas las sesiones se cierran y el enlace deja de servir

#### Scenario: Enlace usado, vencido o falso
- **WHEN** se presenta un token que no está vigente
- **THEN** responde 422 con el mismo mensaje en los tres casos

### Requirement: Segundo factor
El sistema SHALL ofrecer un segundo factor TOTP con códigos de respaldo de un solo uso. MUST cifrar el secreto y MUST exigir la contraseña para activarlo o desactivarlo.

#### Scenario: Activación
- **WHEN** la persona confirma con un código válido el secreto recibido
- **THEN** el segundo factor queda activo y recibe diez códigos de respaldo que no se vuelven a mostrar

#### Scenario: Ingreso en dos pasos
- **WHEN** una cuenta con segundo factor ingresa con la contraseña correcta
- **THEN** no recibe sesión hasta enviar un código válido

#### Scenario: Código repetido
- **WHEN** se presenta un código TOTP o de respaldo ya usado
- **THEN** responde 401

#### Scenario: Adivinar códigos
- **WHEN** ocurren cinco fallos seguidos, aunque entre ellos se repita la contraseña correcta
- **THEN** la cuenta se bloquea temporalmente

#### Scenario: Cambio de contraseña con segundo factor
- **WHEN** una cuenta con segundo factor restablece su contraseña
- **THEN** el segundo factor sigue siendo necesario para ingresar
