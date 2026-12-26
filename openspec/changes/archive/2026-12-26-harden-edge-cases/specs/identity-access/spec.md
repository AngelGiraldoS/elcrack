## ADDED Requirements

### Requirement: Límite de intentos por IP
El sistema MUST limitar los envíos de contraseña por IP, y renovar la sesión MUST NOT gastar ese cupo.

#### Scenario: Demasiados intentos
- **WHEN** una IP supera el cupo de ingreso y registro
- **THEN** responde 429 con `Retry-After`

#### Scenario: Recargas frecuentes
- **WHEN** una persona con sesión recarga la página más veces que ese cupo
- **THEN** su sesión continúa
