## Why

Si una recarga interrumpe la respuesta de refresh, el navegador conserva el token anterior y lo repite.
El sistema lo trataba como robo y cerraba la sesión de una persona legítima.

## What Changes

- Un token repetido hasta 10 segundos después de su primer uso renueva la sesión.
- Pasado ese margen, repetirlo sigue revocando la familia completa.

Riesgo aceptado: un token robado y usado dentro de esos 10 segundos no dispara la detección. Lo mitigan
la cookie HttpOnly, Secure y SameSite=Strict.

## Capabilities

### New Capabilities
Ninguna.

### Modified Capabilities
- `identity-access`: la rotación distingue un reintento inmediato de una reutilización.

## Impact

Módulo `identity` y migración `V2`, que reemplaza `consumed` por `consumed_at`.
