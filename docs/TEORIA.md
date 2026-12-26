# Preguntas teóricas

## 1. ¿Cómo implementarías el patrón Repository en este proyecto?

Como un puerto de salida que define el caso de uso, no como una interfaz de Spring Data expuesta a toda la aplicación.

1. `OrderRepository` vive en `ordering/application/port/out` y habla en términos del dominio: recibe y devuelve `Order`.
2. `OrderPersistenceAdapter` lo implementa en `adapter/out/persistence` y traduce entre `Order` y `OrderJpaEntity`.
3. `OrderJpaRepository`, de Spring Data, es un detalle privado de ese paquete.

Esto permite probar los casos de uso con dobles, sin base de datos, y cambiar la persistencia sin tocar reglas de negocio. También convierte el contrato en un control de seguridad: `findByIdAndUser` exige el dueño, y no existe un método que devuelva el pedido de cualquiera.

El costo es escribir la traducción entre modelos. En un CRUD sin reglas no lo haría: usaría Spring Data directamente.

Los tokens de sesión, los enlaces de recuperación y el segundo factor muestran la ventaja: sus adaptadores usan SQL directo en vez de JPA, porque gastar un token o un código es una sola instrucción condicional, y los casos de uso no se enteran.

## 2. Diferencias entre JPA y Hibernate, y cuándo usar cada uno

JPA (Jakarta Persistence) es una especificación: define anotaciones, `EntityManager`, JPQL y Criteria. No ejecuta nada por sí sola. Hibernate es una implementación de esa especificación y agrega funciones propias.

| | JPA | Hibernate |
|---|---|---|
| Qué es | Contrato estándar | Implementación con extensiones |
| Paquetes | `jakarta.persistence` | `org.hibernate` |
| Portabilidad | Entre proveedores | Ata el código a Hibernate |
| Ejemplos | `@Entity`, `@ManyToOne`, `@Convert` | `@JdbcTypeCode`, `@BatchSize`, `@SQLRestriction` |

En la práctica no se elige uno u otro: se programa contra JPA y Hibernate lo ejecuta. Uso la API de JPA por defecto y recurro a Hibernate cuando resuelve algo que el estándar no cubre. Aquí ocurre dos veces: `default_batch_fetch_size`, para evitar consultas N+1 en el historial, y `@JdbcTypeCode`, para la columna `char(64)` del índice del correo.

Para reportes, cargas masivas o SQL muy específico no usaría ninguno de los dos, sino `JdbcClient` o jOOQ.

## 3. ¿Qué ventajas ofrece React frente a otros frameworks?

- **Composición simple.** Un componente es una función, y la interfaz se describe a partir del estado. Hay pocos conceptos propios que aprender.
- **Ecosistema y contratación.** Tiene más bibliotecas, ejemplos y personas con experiencia que sus alternativas.
- **Libertad de arquitectura.** Se eligen enrutador, estado y formularios según el proyecto.
- **Alcance.** El mismo modelo sirve para móvil con React Native y para servidor con Server Components.
- **Escape automático del contenido.** Reduce el riesgo de XSS si no se inyecta HTML a mano.

Esa libertad también es su desventaja: sin acuerdos, cada equipo termina con una estructura distinta. Angular trae más decisiones resueltas y encaja bien en equipos grandes que buscan uniformidad. Vue tiene una curva más suave. Svelte y Solid suelen enviar menos JavaScript y evitan parte del trabajo de renderizado.

Elegiría React para un e-commerce como este por ecosistema y mantenibilidad, no porque sea el más rápido.

## 4. ¿Cómo organizarías dos días para esta entrega?

Primero un flujo completo y simple; después profundidad. Así, en cualquier momento hay algo que se puede entregar.

**Día 1: backend y riesgo técnico**

| Horas | Trabajo |
|---|---|
| 1 | Leer el caso, escribir especificaciones y decidir qué queda fuera |
| 1 | Repositorio, protección de secretos, Docker y base de datos |
| 2,5 | Modelo, migraciones, registro, login y JWT |
| 2 | Productos: CRUD y búsqueda |
| 1,5 | Pedidos e historial, con sus pruebas |

**Día 2: frontend, calidad y entrega**

| Horas | Trabajo |
|---|---|
| 3 | Sesión, catálogo, detalle, carrito e historial |
| 1 | Validaciones, estados de carga y error, versión móvil |
| 1,5 | Completar pruebas y flujo de extremo a extremo |
| 1,5 | README, teoría, capturas y video |
| 1 | Margen, y ensayo desde un clon limpio |

Las pruebas se escriben junto a cada función, no al final. Si el tiempo no alcanza, recorto primero lo que el caso no pide: segundo factor, recuperación de contraseña, administración web y análisis en CI. Después, las pruebas de frontend, que son opcionales. No recorto seguridad básica, cobertura del backend ni instrucciones de ejecución.
