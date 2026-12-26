# secure-delivery Specification

## Purpose

Evitar que secretos o archivos locales lleguen al repositorio y que la aplicación funcione sin claves propias.

## Requirements

### Requirement: Secretos fuera de Git
El repositorio MUST rechazar commits que contengan secretos o archivos locales sensibles.

#### Scenario: Archivo local de un agente
- **WHEN** se intenta versionar `.claude/settings.local.json`, incluso con `git add -f`
- **THEN** el hook pre-commit bloquea el commit

### Requirement: Comandos de IA sin secretos
La configuración compartida SHALL impedir que un agente ejecute comandos con secretos en línea.

#### Scenario: Token en un comando
- **WHEN** un agente intenta ejecutar un comando con una credencial literal
- **THEN** el hook lo bloquea sin imprimir el valor

### Requirement: Arranque seguro
La aplicación MUST negarse a iniciar si faltan sus claves.

#### Scenario: Clave ausente
- **WHEN** no se configura la clave de cifrado
- **THEN** el arranque falla con un error de configuración
