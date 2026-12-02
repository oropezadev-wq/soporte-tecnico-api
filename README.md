# API de Solicitudes de Soporte Técnico

API RESTful en Java y Spring Boot para que una empresa de servicios tecnológicos registre, consulte, actualice y elimine las solicitudes de soporte técnico de sus clientes, y asigne técnicos para atenderlas.

Proyecto del curso **Desarrollo de los Componentes del Negocio** (IDAT). Los datos se guardan en **PostgreSQL** con JPA, Hibernate y Spring Data JPA; el acceso está protegido con **Spring Security y JWT**, y el costo de cada solicitud se puede consultar en dólares con el tipo de cambio del día, obtenido de una API externa.

## Problema que resuelve

Hoy las solicitudes llegan en papel o por correos desordenados: se pierde información y la atención se retrasa. La API centraliza cada solicitud con su cliente, su prioridad, el técnico asignado y el estado de la atención, y aplica las reglas del negocio para que ninguna solicitud se cierre sin ser atendida ni se pierda el historial.

## Stack

| Componente | Versión |
|---|---|
| Java | 21 |
| Spring Boot (Web, Validation, Data JPA, Security) | 4.1.1 |
| JWT (jjwt) | 0.12.6 |
| RestTemplate y WebClient (API de tipo de cambio) | Spring 7 |
| Hibernate (proveedor de JPA) | 7.4 |
| PostgreSQL | 18 |
| Lombok | 1.18 |
| Swagger UI (springdoc-openapi) | 3.1.1 |
| Maven (incluido con `mvnw`) | 3.9 |
| Pruebas | Postman |

Los datos quedan guardados en la base `soporte_db` (esquema `soporte`) y se conservan al reiniciar la aplicación.

## Arquitectura

```mermaid
flowchart LR
    C[Cliente HTTP<br/>Postman / Swagger / Angular] --> SEC[security<br/>CORS + token JWT]
    SEC --> CT[controller<br/>rutas, @Valid, códigos HTTP]
    CT -- DTO --> SV[service<br/>interfaces + impl<br/>reglas de negocio]
    SV --> RP[repository<br/>interfaces JpaRepository<br/>consultas derivadas y @Query JPQL]
    RP --> H[Hibernate / JPA]
    H --> DB[(PostgreSQL 18<br/>soporte_db.soporte)]
    SV --> MD[model<br/>Solicitud, Cliente, Tecnico]
    SV --> CL[client<br/>RestTemplate o WebClient]
    CL --> API[(API de tipo de cambio<br/>open.er-api.com)]
    CT -. excepciones .-> EX[exception<br/>GlobalExceptionHandler]
```

```
src/main/java/pe/idat/soporte
├── client/        consumo de la API externa de tipo de cambio (RestTemplate y WebClient)
├── config/        AppProperties, CORS y Swagger
├── controller/    recibe las peticiones y valida con @Valid
├── dto/           datos de entrada y salida (records)
├── exception/     manejo de errores con un formato único
├── mapper/        convierte entidades a DTO
├── model/         entidades JPA (@Entity): Persona, Cliente, Tecnico, Solicitud y enums
├── repository/    interfaces de Spring Data JPA
├── security/      Spring Security: reglas de acceso, filtro y servicio JWT
└── service/       reglas del negocio y transacciones (interfaces y service/impl)
src/test/java/...  pruebas de modelo, repositorio, servicio y API
database/          scripts SQL: base, esquema, tablas y datos de ejemplo
postman/           colección de pruebas funcionales
docs/img/          capturas
```

## Base de datos

```mermaid
erDiagram
    clientes ||--o{ solicitudes : "reporta"
    tecnicos |o--o{ solicitudes : "atiende"
    clientes {
        BIGINT id PK
        VARCHAR nombre
        VARCHAR email UK
        VARCHAR telefono
        VARCHAR empresa
    }
    tecnicos {
        BIGINT id PK
        VARCHAR nombre
        VARCHAR email UK
        VARCHAR telefono
        VARCHAR especialidad
        BOOLEAN activo
    }
    solicitudes {
        BIGINT id PK
        VARCHAR titulo
        VARCHAR descripcion
        VARCHAR prioridad
        VARCHAR estado
        NUMERIC costo "14,2"
        BIGINT cliente_id FK
        BIGINT tecnico_id FK
        TIMESTAMP fecha_creacion
        TIMESTAMP fecha_actualizacion
        BIGINT version
    }
```

| Script | Qué hace |
|---|---|
| `database/01_crear_base_de_datos.sql` | Crea la base `soporte_db` (una sola vez) |
| `database/02_crear_esquema_y_tablas.sql` | Crea el esquema `soporte`, las 3 tablas, llaves foráneas e índices |
| `database/03_datos_iniciales.sql` | Carga 2 clientes, 2 técnicos y 3 solicitudes de ejemplo |

Los scripts 02 y 03 se pueden ejecutar varias veces: solo crean lo que falta y no duplican datos. La aplicación los ejecuta sola al arrancar, y Hibernate (`ddl-auto=validate`) comprueba que las tablas coincidan con las entidades.

### Persistencia con JPA

- `@Entity` y `@Table` en cada entidad, `@Id` con `GenerationType.IDENTITY` y `@Column` con `nullable` y `length`.
- `@ManyToOne` de la solicitud hacia el cliente y el técnico.
- `BigDecimal` con `precision = 14, scale = 2` para el costo.
- Consultas derivadas (`findByEmailIgnoreCase`) y `@Query` con JPQL y `join fetch`.
- `@Transactional`: si una regla falla (`RuntimeException`), se hace rollback.
- `@Version`: bloqueo optimista; si dos peticiones modifican la misma solicitud a la vez, la segunda recibe **409**.

## Cómo ejecutarlo

Requisitos: **JDK 21**, **IntelliJ IDEA** y **PostgreSQL 18**. Maven no hace falta instalarlo: viene incluido en el proyecto.

1. Descargar el repositorio:
   ```bash
   git clone https://github.com/oropezadev-wq/soporte-tecnico-api.git
   ```
   o en GitHub: *Code → Download ZIP*.
2. Crear la base de datos, de una de estas dos formas:
   - **PostgreSQL instalado**: en pgAdmin, abrir el *Query Tool* sobre la base `postgres` y ejecutar `database/01_crear_base_de_datos.sql`.
   - **Docker**: `docker compose up -d` (levanta PostgreSQL 18 con la base `soporte_db` ya creada).
3. Revisar la conexión en `src/main/resources/application.properties`. Por defecto usa el usuario `postgres` con clave `postgres`; si la clave es otra, se cambia ahí o con las variables de entorno `DB_USUARIO` y `DB_CLAVE`:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/soporte_db?currentSchema=soporte
   spring.datasource.username=${DB_USUARIO:postgres}
   spring.datasource.password=${DB_CLAVE:postgres}
   ```
4. Abrir la carpeta en IntelliJ IDEA (*File → Open*) y esperar a que termine de cargar las dependencias.
5. Ejecutar la clase `SoporteTecnicoApiApplication` (botón *Run*).
6. Iniciar sesión con el usuario **admin** y la clave **admin** (ver [Seguridad](#seguridad-con-jwt)).

Al arrancar se crean el esquema y las tablas, y se cargan los datos de ejemplo (2 clientes, 2 técnicos y 3 solicitudes).

- API: <http://localhost:8080/api/v1>
- Swagger UI: <http://localhost:8080/swagger-ui.html>

![Swagger UI](docs/img/swagger-ui.png)

## Configuración (`AppProperties`)

Todo lo propio de la aplicación está en `application.properties` con el prefijo `app` y se lee en el record `AppProperties` (`@ConfigurationProperties(prefix = "app")`, registrado con `@ConfigurationPropertiesScan` en la clase principal). Si falta un valor o no es válido (por ejemplo, una clave JWT de menos de 32 caracteres), la aplicación no arranca y dice cuál es.

```properties
app.jwt.secret=${JWT_SECRET:clave-de-desarrollo-...}
app.jwt.expiration-minutes=60
app.admin.username=${ADMIN_USUARIO:admin}
app.admin.password=${ADMIN_CLAVE:admin}
app.admin.email=admin@soporte.pe
app.cors.allowed-origins=http://localhost:4200,http://localhost:3000
app.tipo-cambio.url=https://open.er-api.com/v6/latest/USD
app.tipo-cambio.moneda=PEN
app.tipo-cambio.cliente=resttemplate
app.tipo-cambio.timeout-segundos=5
app.tipo-cambio.reintentos=2
```

Fuera de clase, la clave JWT y la del administrador se pasan con las variables de entorno `JWT_SECRET` y `ADMIN_CLAVE`, no se dejan las de ejemplo.

## Seguridad con JWT

1. `POST /api/v1/auth/login` con `{ "username": "admin", "password": "admin" }` devuelve un token:
   ```json
   { "token": "eyJhbGciOi...", "tipo": "Bearer", "expiraEnMinutos": 60 }
   ```
2. Las demás peticiones a `/api/**` llevan el encabezado `Authorization: Bearer <token>`. En Swagger UI se pega el token en el botón **Authorize**.
3. Sin token, con un token vencido o alterado, la respuesta es **401**.

| Ruta | Acceso |
|---|---|
| `POST /api/v1/auth/login` | libre |
| `GET /api/v1/tipo-cambio` | libre (dato público) |
| Swagger UI y `/v3/api-docs` | libre |
| Resto de `/api/**` | token de un usuario con rol `ADMIN` |

La clave del administrador se guarda cifrada con BCrypt al arrancar; el token se firma con `app.jwt.secret` y vence a los `app.jwt.expiration-minutes` minutos.

## CORS

Solo las páginas de `app.cors.allowed-origins` pueden llamar a la API desde el navegador: el frontend en Angular (`http://localhost:4200`) y otra aplicación en `http://localhost:3000`. Para agregar otra basta con sumarla a esa lista. Se permiten los métodos GET, POST, PUT, PATCH, DELETE y OPTIONS; el navegador guarda la respuesta del *preflight* (`OPTIONS`) durante 3600 segundos. Un origen que no está en la lista recibe **403**.

## Tipo de cambio (API externa)

La API consulta el dólar en <https://open.er-api.com/v6/latest/USD> (gratuita, sin clave) y toma el valor de `rates.PEN`. Hay dos clientes y se elige uno con `app.tipo-cambio.cliente`:

| Cliente | Cómo trabaja | Cuándo conviene |
|---|---|---|
| `resttemplate` (por defecto) | Bloqueante: el hilo espera la respuesta (`getForObject`) | Pocas llamadas; lo más sencillo |
| `webclient` | Reactivo, con límite de tiempo y reintentos si la API externa falla un momento | Mucho tráfico (por ejemplo, una casa de cambio) |

`GET /api/v1/solicitudes/{id}/costo-dolares` divide el costo en soles entre el tipo de cambio y redondea a 2 decimales:

```json
{ "solicitudId": 2, "costoSoles": 150.00, "tipoCambio": 3.478704, "costoDolares": 43.12, "cliente": "RestTemplate" }
```

Si la API externa no responde a tiempo o falla, la respuesta es **503** con el formato de error de siempre.

## Endpoints

Base: `/api/v1`. Todas piden token salvo el login y el tipo de cambio.

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| POST | `/auth/login` | Iniciar sesión y obtener el token | 200, 400, 401 |
| GET | `/tipo-cambio` | Tipo de cambio del día (USD → PEN) | 200, 503 |
| POST | `/clientes` | Registrar un cliente | 201, 400, 409 |
| GET | `/clientes` | Listar clientes | 200 |
| GET | `/clientes/{id}` | Obtener un cliente | 200, 404 |
| GET | `/clientes/{id}/solicitudes` | Solicitudes de un cliente | 200, 404 |
| PUT | `/clientes/{id}` | Actualizar un cliente | 200, 400, 404, 409 |
| DELETE | `/clientes/{id}` | Eliminar un cliente sin solicitudes | 204, 404, 409 |
| POST | `/tecnicos` | Registrar un técnico | 201, 400, 409 |
| GET | `/tecnicos?especialidad=REDES` | Listar técnicos (filtro opcional) | 200, 400 |
| GET | `/tecnicos/{id}` | Obtener un técnico | 200, 404 |
| GET | `/tecnicos/{id}/solicitudes` | Solicitudes asignadas a un técnico | 200, 404 |
| PUT | `/tecnicos/{id}` | Actualizar un técnico | 200, 400, 404, 409 |
| DELETE | `/tecnicos/{id}` | Eliminar un técnico sin solicitudes | 204, 404, 409 |
| POST | `/solicitudes` | Registrar una solicitud | 201, 400, 404 |
| GET | `/solicitudes?estado=ABIERTA&prioridad=ALTA` | Listar solicitudes (filtros opcionales) | 200, 400 |
| GET | `/solicitudes/{id}` | Obtener una solicitud | 200, 404 |
| GET | `/solicitudes/{id}/costo-dolares` | Costo de la solicitud en dólares | 200, 404, 409, 503 |
| PUT | `/solicitudes/{id}` | Actualizar título, descripción, prioridad y costo | 200, 400, 404, 409 |
| PATCH | `/solicitudes/{id}/tecnico` | Asignar un técnico | 200, 400, 404, 409 |
| PATCH | `/solicitudes/{id}/estado` | Cambiar el estado | 200, 400, 404, 409 |
| DELETE | `/solicitudes/{id}` | Eliminar una solicitud ABIERTA o CANCELADA | 204, 404, 409 |

### Reglas del negocio

```mermaid
stateDiagram-v2
    [*] --> ABIERTA
    ABIERTA --> EN_PROCESO: se asigna técnico
    ABIERTA --> CANCELADA
    EN_PROCESO --> RESUELTA
    EN_PROCESO --> CANCELADA
    RESUELTA --> CERRADA
    RESUELTA --> EN_PROCESO: se reabre
    CERRADA --> [*]
    CANCELADA --> [*]
```

- Toda solicitud empieza **ABIERTA** y pasa a **EN_PROCESO** al asignarle un técnico; no se pueden saltar estados.
- Una solicitud CERRADA o CANCELADA ya no se modifica, y solo se eliminan las ABIERTAS o CANCELADAS.
- El email de clientes y técnicos es único, y no se elimina a quien tenga solicitudes.

Los errores responden **400** (datos inválidos), **401** (falta el token o no es válido), **404** (no existe), **409** (rompe una regla del negocio, o el registro cambió mientras se editaba) o **503** (la API de tipo de cambio no respondió).

### Ejemplos de uso

Se pueden probar desde Swagger UI o Postman, después de iniciar sesión.

**1. Registrar una solicitud**: `POST /api/v1/solicitudes`

```json
{
  "titulo": "La impresora no imprime",
  "descripcion": "Muestra papel atascado con la bandeja vacía",
  "prioridad": "ALTA",
  "costo": 80.00,
  "clienteId": 1
}
```

El `costo` es opcional. Respuesta **201 Created**: la solicitud queda `ABIERTA` y sin técnico.

```json
{
  "id": 4,
  "titulo": "La impresora no imprime",
  "prioridad": "ALTA",
  "estado": "ABIERTA",
  "costo": 80.00,
  "clienteId": 1,
  "clienteNombre": "María Quispe",
  "tecnicoId": null
}
```

**2. Asignar un técnico**: `PATCH /api/v1/solicitudes/4/tecnico` con `{ "tecnicoId": 1 }` → **200 OK** y el estado pasa a `EN_PROCESO`.

**3. Cambiar el estado**: `PATCH /api/v1/solicitudes/4/estado` con `{ "estado": "RESUELTA" }` → **200 OK**.

**4. Error de regla del negocio**: pedir `{ "estado": "CERRADA" }` a una solicitud `ABIERTA` → **409 Conflict**, porque no se pueden saltar estados.

**5. Error de validación**: `POST /api/v1/clientes` con el nombre vacío y un email sin `@` → **400 Bad Request** con el mensaje de cada campo:

```json
{
  "estado": 400,
  "error": "Bad Request",
  "mensaje": "Hay datos inválidos en la solicitud",
  "errores": {
    "nombre": "El nombre es obligatorio",
    "email": "El email no tiene un formato válido"
  }
}
```

## Pruebas con Postman

Importar `postman/soporte-tecnico-api.postman_collection.json` en Postman y ejecutarla con el **Runner** con la API levantada. Son 33 peticiones con 59 tests, en orden: la primera inicia sesión y guarda el token, que la colección envía en todas las demás; cada petición guarda los ids que usan las siguientes. Cada corrida usa correos nuevos, así que se puede repetir sin vaciar la base.

Las pruebas automáticas (`./mvnw test`) usan otra base, `soporte_test`, que debe existir en el mismo PostgreSQL; su esquema se recrea en cada corrida.

## Equipo

| Apellidos | Nombres | Rol |
|---|---|---|
| Lopez Marmanillo | Abraham Sebastiam | Capa de presentación: controladores REST, validaciones de entrada y Swagger |
| Oropeza Ávila | Wali Jhonatan | Líder del proyecto y capa de negocio: servicios, reglas y manejo de excepciones |
| Pascual Cárdenas | Rony Emerzon | Capa de datos: entidades JPA, repositorios, scripts SQL y pruebas con Postman |
