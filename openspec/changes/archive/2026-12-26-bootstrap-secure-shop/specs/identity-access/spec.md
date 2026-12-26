## ADDED Requirements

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
El sistema SHALL rotar el refresh token en cada uso y MUST revocar la familia completa si detecta reutilización.

#### Scenario: Token robado
- **WHEN** se presenta un refresh token ya usado
- **THEN** responde 401 y ningún token de esa familia vuelve a funcionar

#### Scenario: Petición sin token CSRF
- **WHEN** se llama a refresh sin el encabezado CSRF
- **THEN** responde 403

### Requirement: Cifrado de datos personales
El sistema MUST cifrar correo, nombre y dirección con AES-256-GCM antes de persistirlos.

#### Scenario: Lectura directa de la base
- **WHEN** se consulta la tabla con SQL
- **THEN** no aparece ningún dato personal en texto plano
