# elcrack: e-commerce full stack

Tienda con productos, usuarios y pedidos. Backend en Java 21 y Spring Boot 4.2, frontend en React 19 y PostgreSQL 18.

![Catálogo](docs/evidencias/01-catalogo.png)

- Demostración del flujo completo: [video](docs/evidencias/demo.webm) y [capturas](docs/evidencias)
- [Respuestas teóricas](docs/TEORIA.md)
- [Modelo de seguridad y uso de IA](SECURITY.md)
- [Especificaciones OpenSpec](openspec/specs)

## Ejecutar con Docker

Necesitas Docker y OpenSSL.

```bash
./scripts/init-secrets.sh
```

```bash
docker compose up -d --build --wait
```

| Qué | Dónde |
|---|---|
| Tienda | http://localhost:8088 |
| Swagger UI | http://localhost:8088/swagger-ui/index.html |
| OpenAPI | http://localhost:8088/v3/api-docs |
| Correos de la demostración (Mailpit) | http://localhost:8025 |

El primer comando genera claves y contraseñas únicas en `secrets/`, que Git ignora, y activa los hooks. La cuenta de administración es `admin@elcrack.test` y su contraseña está en `secrets/admin_password`.

Usa Chrome, Edge o Firefox. Safari no guarda cookies `Secure` en `http://localhost`; para probar ahí, copia `.env.example` a `.env` y pon `COOKIE_SECURE=false`.

## Ejecutar sin contenedores

Necesitas JDK 21, Node 24 y Docker para la base de datos.

```bash
./scripts/dev-backend.sh
```

En otra terminal:

```bash
cd frontend && npm ci && npm run dev
```

La tienda queda en http://localhost:5173 y Vite reenvía `/api` al puerto 8080.

## Pruebas

| Comando | Qué cubre |
|---|---|
| `cd backend && ./mvnw verify` | 71 unitarias y de arquitectura, 51 de integración con MockMvc y PostgreSQL real |
| `cd frontend && npm run test:coverage` | 55 de componentes y estado |
| `cd frontend && npm run e2e` | 7 en navegador contra Docker, con accesibilidad WCAG AA |

Cobertura de líneas: 97 % en backend y 99 % en frontend. Ambos builds fallan por debajo de 80 %. La primera vez, el e2e necesita `npx playwright install chromium`.

## API

Todas las rutas empiezan por `/api/v1`. Los errores siguen Problem Details (RFC 9457) e incluyen un `code` estable.

| Método y ruta | Acceso | Descripción |
|---|---|---|
| `POST /auth/register` | Público | Crea un cliente |
| `POST /auth/login` | Público | Devuelve el access token y deja el refresh token en una cookie. Con segundo factor, solo devuelve `mfaToken` |
| `POST /auth/login/mfa` | `mfaToken` | Completa el ingreso con un código |
| `POST /auth/password/forgot` | Público | Envía un enlace de recuperación; siempre responde 202 |
| `POST /auth/password/reset` | Enlace | Cambia la contraseña y cierra todas las sesiones |
| `GET /auth/mfa`, `POST /auth/mfa/{setup,confirm,disable}` | Autenticado | Administra el segundo factor |
| `GET /auth/csrf` | Público | Entrega la cookie CSRF |
| `POST /auth/refresh` | Cookie y CSRF | Rota la sesión |
| `POST /auth/logout` | Cookie y CSRF | Revoca la sesión |
| `GET /auth/me` | Autenticado | Perfil |
| `GET /products` | Público | Filtros `name`, `category`, `minPrice`, `maxPrice`; además `sort`, `page`, `size` |
| `GET /products/{id}` | Público | Detalle |
| `POST /products`, `PUT /products/{id}`, `DELETE /products/{id}` | ADMIN | Administración. `PUT` acepta `version` y responde 409 si el producto cambió |
| `POST /orders` | Autenticado | Crea un pedido; exige `Idempotency-Key` |
| `GET /orders`, `GET /orders/{id}` | Dueño | Historial y detalle |

## Arquitectura

Monolito modular con tres módulos: `identity`, `catalog` y `ordering`. Cada uno es un hexágono:

```
adapter/in   (web, tareas, arranque)  ->  application/port/in
                                          application (casos de uso) -> domain
adapter/out  (JPA, JWT, correo)       <-  application/port/out
```

ArchUnit hace fallar el build si el dominio importa Spring o JPA, si un controlador toca la persistencia o si el núcleo de pedidos depende de otro módulo.

```mermaid
erDiagram
    USERS ||--o{ ORDERS : realiza
    USERS ||--o{ REFRESH_TOKENS : tiene
    USERS ||--o{ ONE_TIME_TOKENS : recibe
    USERS ||--o| MFA_CREDENTIALS : protege
    MFA_CREDENTIALS ||--o{ MFA_RECOVERY_CODES : incluye
    ORDERS ||--|{ ORDER_ITEMS : contiene
    PRODUCTS ||--o{ ORDER_ITEMS : aparece_en
    PRODUCTS ||--o| PHYSICAL_PRODUCTS : es
    PRODUCTS ||--o| DIGITAL_PRODUCTS : es
```

### Decisiones

- **Herencia en dos formas.** `Product` usa `JOINED` con `PhysicalProduct` y `DigitalProduct`, y así cada tabla conserva sus `NOT NULL`. `AuditableEntity` es `@MappedSuperclass` y comparte identidad y fechas.
- **Pedido y producto se relacionan con una entidad propia.** `order_items` guarda cantidad, nombre y precio pagado. Cambiar el catálogo no altera pedidos anteriores.
- **La aplicación usa `@Service` y `@Transactional`.** Es la única concesión a Spring fuera de los adaptadores: evita escribir decoradores de transacción sin acoplar reglas de negocio.
- **Las entidades JPA de pedidos referencian las de usuario y producto.** Acopla los adaptadores de persistencia, a cambio de relaciones JPA y claves foráneas reales. Los dominios siguen separados.
- **Patrones donde resuelven algo:** Repository y Adapter en los puertos, Template Method en `Product.reserve`, Specification en la búsqueda y Value Object en `Money` y `Email`.
- **TypeScript 6.0 en vez de 7.** `typescript-eslint` todavía no admite la versión 7 y no quise perder el análisis estático.

### Retos encontrados

- PostgreSQL no permite `FOR UPDATE` sobre los `LEFT JOIN` que genera la herencia `JOINED`. Bloqueo las filas base con SQL nativo, siempre ordenadas, y después cargo las entidades. Una prueba lanza 20 compras simultáneas sobre 5 unidades y comprueba que se venden 5.
- Un login fallido debe responder con error y aun así guardar el contador. `SessionService` no revierte la transacción ante errores de dominio.
- Zod intenta usar `new Function`, que la CSP bloquea. Se detectó porque el e2e falla ante cualquier error de consola.
- Una recarga puede cortar la respuesta de la renovación y repetir el token anterior, que parecía robado. Hay un margen de 10 segundos para reintentos, y el frontend serializa las renovaciones entre pestañas con Web Locks.
- El servidor cobra siempre el precio vigente, pero el carrito guarda el que se vio al agregar. La web lo actualiza al abrirlo y antes de confirmar, y no compra si algo cambió.
- Guardar un formulario de producto abierto antes de una venta reponía las unidades vendidas. Cada producto lleva una versión y la edición atrasada responde 409.
- Acertar la contraseña reiniciaba el contador de fallos. Con segundo factor eso habría permitido probar códigos sin límite, así que ahora solo se reinicia al completar los dos pasos.

### Limitaciones

- El rate limiting vive en memoria. Con varias réplicas debe pasar a Redis.
- Docker Compose sirve HTTP en localhost. En producción hace falta un terminador TLS delante.
- No hay pagos. Los correos llegan a Mailpit; para enviarlos de verdad hay que configurar `MAIL_HOST`, `MAIL_USER`, `PUBLIC_URL` y la contraseña del SMTP como secreto `spring.mail.password`.
- Quien pierda el teléfono y los códigos de respaldo no puede recuperar la cuenta sin ayuda del equipo.
- El registro responde 409 si el correo ya existe, así que permite averiguar si alguien tiene cuenta. Evitarlo requiere confirmar por correo.
- Quien conozca un correo puede bloquear esa cuenta 15 minutos a propósito. Lo frena en parte el límite por IP.
- Una sesión en uso se renueva sin tope total; solo vence tras 7 días sin actividad.
- Un access token ya emitido sigue siendo válido hasta 10 minutos después de cerrar sesión o cambiar la contraseña.
