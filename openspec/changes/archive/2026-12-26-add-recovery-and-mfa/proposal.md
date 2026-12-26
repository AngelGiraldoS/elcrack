## Why

Quien olvida su contraseña pierde la cuenta, y una contraseña filtrada basta para entrar. Faltan una recuperación
segura y un segundo factor.

## What Changes

- Recuperación por correo con un enlace de un solo uso que vence en 30 minutos.
- Segundo factor opcional con aplicación de autenticación (TOTP) y códigos de respaldo.
- El ingreso de una cuenta con segundo factor pasa a tener dos pasos.
- Aviso por correo cuando cambia la contraseña o el segundo factor.

## Capabilities

### New Capabilities
Ninguna.

### Modified Capabilities
- `identity-access`: recuperación de contraseña y segundo factor.
- `web-storefront`: pantallas de recuperación, segundo paso y seguridad de la cuenta.

## Impact

Migración `V4`. `POST /auth/login` puede responder `mfaToken` en lugar de la sesión. Se necesita un servidor SMTP;
la demostración usa Mailpit, que no envía nada a Internet.
