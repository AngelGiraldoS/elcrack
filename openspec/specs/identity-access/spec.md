# identity-access Specification

## Purpose

Permitir que cada persona cree una cuenta y mantenga una sesión segura, protegiendo sus credenciales y datos personales.

## Requirements

### Requirement: Registro de usuarios
El sistema SHALL registrar usuarios con rol CUSTOMER y MUST guardar la contraseña con Argon2id.

#### Scenario: Registro válido
- **WHEN** se envía nombre, correo libre y contraseña de al menos 12 caracteres
- **THEN** responde 201 sin exponer la contraseña ni su hash

#### Scenario: Correo repetido
- **WHEN** el correo ya existe, sin importar mayúsculas
- **THEN** responde 409

#### Scenario: Intento de elegir rol
- **WHEN** la petición incluye un campo no permitido como `role`
- **THEN** responde 400 y no crea el usuario

### Requirement: Inicio de sesión
El sistema SHALL emitir un JWT ES256 de corta duración y un refresh token en cookie HttpOnly, Secure y SameSite=Strict.

#### Scenario: Credenciales inválidas
- **WHEN** el correo no existe o la contraseña es incorrecta
- **THEN** responde 401 con el mismo mensaje en ambos casos

#### Scenario: Fuerza bruta
- **WHEN** ocurren cinco fallos seguidos en una cuenta
- **THEN** la cuenta se bloquea temporalmente aunque la siguiente contraseña sea correcta

### Requirement: Rotación de sesión
El sistema SHALL rotar el refresh token en cada uso y MUST revocar la familia completa si un token se repite más de 10 segundos después de su primer uso.

#### Scenario: Token robado
- **WHEN** se presenta un refresh token usado hace más de 10 segundos
- **THEN** responde 401 y ningún token de esa familia vuelve a funcionar

#### Scenario: Recarga que interrumpe la respuesta
- **WHEN** el navegador repite el token anterior dentro de los 10 segundos siguientes a su primer uso
- **THEN** responde 200 y la sesión continúa

#### Scenario: Petición sin token CSRF
- **WHEN** se llama a refresh sin el encabezado CSRF
- **THEN** responde 403

### Requirement: Cifrado de datos personales
El sistema MUST cifrar correo, nombre y dirección con AES-256-GCM antes de persistirlos.

#### Scenario: Lectura directa de la base
- **WHEN** se consulta la tabla con SQL
- **THEN** no aparece ningún dato personal en texto plano

### Requirement: Límite de intentos por IP
El sistema MUST limitar los envíos de contraseña por IP, y renovar la sesión MUST NOT gastar ese cupo.

#### Scenario: Demasiados intentos
- **WHEN** una IP supera el cupo de ingreso y registro
- **THEN** responde 429 con `Retry-After`

#### Scenario: Recargas frecuentes
- **WHEN** una persona con sesión recarga la página más veces que ese cupo
- **THEN** su sesión continúa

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
