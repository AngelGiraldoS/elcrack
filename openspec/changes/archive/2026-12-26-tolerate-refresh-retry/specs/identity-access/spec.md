## MODIFIED Requirements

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
