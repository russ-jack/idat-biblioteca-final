# Informe Técnico — API RESTful de Gestión de Biblioteca Universitaria (IDAT)

**Curso:** Desarrollo de los Componentes del Negocio

**Evaluación:** Final

**Institución:** IDAT — Escuela de Tecnología

**Proyecto:** `biblioteca-api` — Spring Boot 3.2.4 / Java 17 / MySQL 8.0

**Fecha:** diciembre de 2026

| Integrante | Rol en el equipo | Servicio externo asignado |
|---|---|---|
| [Integrante 1] | Analista de datos y seguridad | OpenLibrary ISBN (RestTemplate síncrono) |
| [Integrante 2] | Desarrollador de servicios | OpenLibrary Search (WebClient asíncrono) |
| [Integrante 3] | QA y documentación | Nager.Date feriados Perú (RestTemplate síncrono) |

**Repositorio:** `https://github.com/[usuario]/biblioteca-idat` *(público o con permiso de lectura para el docente)*

**Colección Postman:** `postman/Biblioteca_IDAT.postman_collection.json`

---

## 1. Resumen ejecutivo

El presente proyecto implementa una API RESTful para la gestión integral de una biblioteca universitaria: catálogo de libros, préstamos, devoluciones, usuarios y roles. La solución se construyó con **Java 17 + Spring Boot 3.2.4**, persistencia relacional en **MySQL 8.0** mediante **JPA / Hibernate y Spring Data**, seguridad **sin estado con JWT (access + refresh token)** y **autorización granular por rol** (`ROLE_ADMIN`, `ROLE_USUARIO`). La documentación interactiva se expone con **Swagger / OpenAPI 3** y las pruebas se automatizaron con una colección de **Postman**, un script de verificación de extremo a extremo (35 casos) y pruebas unitarias **JUnit 5 + Mockito** (9 casos).

Resultados de la última ejecución verificada:

| Métrica | Resultado |
|---|---|
| Casos de integración ejecutados contra la API en vivo | **35 / 35 exitosos** |
| Pruebas unitarias JUnit | **9 / 9 exitosas, 0 fallos** |
| Endpoints documentados en OpenAPI | **24 operaciones en 5 etiquetas** |
| Cobertura funcional de roles | ADMIN y USUARIO verificados con respuestas 401 / 403 |

---

## 2. Descripción del sistema

### 2.1 Problema

Las bibliotecas universitarias gestionan préstamos de forma manual o con software limitado, lo que dificulta controlar el stock, los vencimientos, el historial por usuario y los permisos de operación.

### 2.2 Alcance de la solución

| Necesidad | Solución implementada |
|---|---|
| Registro y consulta de libros | CRUD con eliminación lógica (`activo = false`) y control de stock |
| Registro de usuarios y roles | Registro público (`ROLE_USUARIO`), alta de roles por ADMIN y activación/desactivación de cuentas |
| Préstamos y devoluciones | Registro transaccional que descuenta stock y devolución que lo repone de forma atómica |
| Consulta de historial | Endpoint `mis-prestamos` que resuelve el usuario desde el JWT |
| Control de acceso | Reglas por ruta en `SecurityConfig` + `@PreAuthorize` por método |
| Integraciones | Tres APIs externas: ISBN, búsqueda de libros y feriados nacionales |

### 2.3 Arquitectura por capas

```
Cliente (Postman / Swagger UI)
        │  HTTP + JWT (Authorization: Bearer)
        ▼
┌──────────────────────────────────────────────────────────┐
│ Seguridad: JwtAuthenticationFilter → SecurityFilterChain │
│            + @PreAuthorize (method security)             │
├──────────────────────────────────────────────────────────┤
│ Controller: Auth, Libro, Prestamo, Usuario, ExternalApi  │
├──────────────────────────────────────────────────────────┤
│ Service: reglas de negocio + @Transactional              │
├──────────────────────────────────────────────────────────┤
│ Repository: Spring Data JPA + 6 consultas @Query         │
├──────────────────────────────────────────────────────────┤
│ Entity: Usuario, Rol, Libro, Prestamo (JPA/Hibernate)    │
└──────────────────────────────────────────────────────────┘
        │ JDBC
        ▼
   MySQL 8.0 (biblioteca_idat)
```

**Estructura del código:**

```
src/main/java/pe/edu/idat/biblioteca/
├── config/        DataInitializer (seed), OpenApiConfig, ExternalClientConfig
├── controller/    AuthController, LibroController, PrestamoController, UsuarioController, ExternalApiController
├── dto/           AuthDto, LibroDto, PrestamoDto, UsuarioDto (records con Bean Validation)
├── entity/        Usuario, Rol, Libro, Prestamo, EstadoPrestamo
├── exception/     GlobalExceptionHandler, ResourceNotFoundException, BusinessRuleException
├── repository/    UsuarioRepository, RolRepository, LibroRepository, PrestamoRepository
├── security/      JwtService, JwtAuthenticationFilter, SecurityConfig, CustomUserDetailsService
└── service/       AuthService, LibroService, PrestamoService, UsuarioService, external/*
```

La separación **Entity → DTO → Service → Controller** evita exponer entidades JPA en la API y mantiene la lógica de negocio fuera de los controladores.

---

## 3. Modelo de datos

### 3.1 Diagrama entidad-relación

![Diagrama Entidad-Relación](evidencias/00-diagrama-er.png)

### 3.2 Entidades y relaciones

| Entidad | Tabla | Atributos principales | Relaciones |
|---|---|---|---|
| `Rol` | `roles` | `id`, `nombre` (UK), `descripcion` | Muchos a muchos con `Usuario` vía `usuario_roles` |
| `Usuario` | `usuarios` | `id`, `codigo_universitario` (UK), `nombres`, `apellidos`, `email` (UK), `password` (BCrypt), `activo`, `fecha_registro` | N:M con `Rol`; 1:N con `Prestamo` |
| `Libro` | `libros` | `id`, `isbn` (UK), `titulo`, `autor`, `editorial`, `anio_publicacion`, `categoria`, `stock_total`, `stock_disponible`, `activo` | 1:N con `Prestamo` |
| `Prestamo` | `prestamos` | `id`, `fecha_prestamo`, `fecha_devolucion_esperada`, `fecha_devolucion_real`, `estado`, `observaciones` | N:1 con `Usuario` y con `Libro` |

### 3.3 Normalización y decisiones de diseño

- La relación **muchos a muchos** `Usuario ↔ Rol` se resuelve con la tabla intermedia `usuario_roles` (clave primaria compuesta).
- El préstamo **no duplica** datos del libro ni del usuario: solo almacena las claves foráneas.
- Se agregó **eliminación lógica** (`activo`) en `libros` y `usuarios` para no perder el historial de préstamos por restricciones de clave foránea.
- `stock_disponible` se mantiene por separado de `stock_total` para reflejar ejemplares prestados sin consultas agregadas en cada lectura.

### 3.4 Consultas personalizadas (`@Query`)

| Repositorio | Consulta | Propósito |
|---|---|---|
| `LibroRepository` | `buscarPorTituloOAutor(termino)` | Búsqueda parcial por título o autor |
| `LibroRepository` | `buscarDisponiblesPorCategoria(categoria)` | Catálogo filtrado con `stock_disponible > 0` |
| `UsuarioRepository` | `buscarPorNombreOCodigo(texto)` | Búsqueda de usuarios por nombre, apellido o código |
| `UsuarioRepository` | `buscarPorNombreRol(rol)` | Filtra usuarios según el nombre del rol |
| `PrestamoRepository` | `buscarPorUsuario(email)` | Historial de préstamos del usuario autenticado |
| `PrestamoRepository` | `buscarVencidos(fecha)` | Préstamos activos con fecha de devolución superada |

---

## 4. Seguridad con JWT y control de acceso

### 4.1 Flujo de autenticación

```
1. POST /api/auth/login  →  AuthService valida credenciales con DaoAuthenticationProvider (BCrypt)
2. JwtService.generateAccessToken()   → claim type = ACCESS, exp = 1 hora
   JwtService.generateRefreshToken()  → claim type = REFRESH, exp = 7 días
3. El cliente envía  Authorization: Bearer <accessToken>
4. JwtAuthenticationFilter:
      - extrae el username y el claim "type"
      - descarta refresh tokens en rutas protegidas
      - valida firma y expiración
      - carga UserDetails y publica la autenticación en el SecurityContext
5. SecurityFilterChain autoriza por ruta; @PreAuthorize autoriza por método
6. POST /api/auth/refresh → valida type = REFRESH y emite un nuevo access token
```

### 4.2 Decisiones de seguridad relevantes

- **Sin estado:** `SessionCreationPolicy.STATELESS`; no se crean sesiones HTTP.
- **Tokens tipados:** el claim `type` impide usar un refresh token como access token (verificado con prueba automatizada).
- **Contraseñas:** hash BCrypt, nunca en texto plano.
- **Mensajes diferenciados:** `401` cuando falta o es inválido el token; `403` cuando el rol no alcanza.
- **Protección de endpoints asíncronos:** los endpoints que devuelven `Mono` (WebClient) se re-despachan de forma asíncrona; el filtro JWT se ejecuta también en ese despacho (`shouldNotFilterAsyncDispatch() = false`) para que el contexto de seguridad no se pierda y no se responda `401` con un token válido.

### 4.3 Matriz de acceso

| Recurso | Público | ROLE_USUARIO | ROLE_ADMIN |
|---|:---:|:---:|:---:|
| `POST /api/auth/register`, `/login`, `/refresh` | ✅ | ✅ | ✅ |
| `GET /api/libros/**` (catálogo, búsqueda, disponibles) | ❌ | ✅ | ✅ |
| `POST/PUT/DELETE /api/libros/**` | ❌ | ❌ | ✅ |
| `GET /api/prestamos/mis-prestamos` | ❌ | ✅ | ✅ |
| `GET /api/prestamos`, `/vencidos`, `POST`, `PATCH devolución` | ❌ | ❌ | ✅ |
| `GET/PUT/PATCH /api/usuarios/**` | ❌ | ❌ | ✅ |
| `GET /api/externo/**` | ❌ | ✅ | ✅ |
| Swagger UI / OpenAPI | ✅ | ✅ | ✅ |

---

## 5. Catálogo de endpoints

### 5.1 Autenticación — `/api/auth` (público)

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| POST | `/api/auth/register` | Registra un usuario con `ROLE_USUARIO` | `201 Created` |
| POST | `/api/auth/login` | Autentica y devuelve access + refresh token | `200 OK` |
| POST | `/api/auth/refresh` | Renueva el access token | `200 OK` |

### 5.2 Libros — `/api/libros`

| Método | Ruta | Rol | Respuesta |
|---|---|---|---|
| GET | `/api/libros` | ADMIN, USUARIO | `200 OK` |
| GET | `/api/libros/{id}` | ADMIN, USUARIO | `200 OK` / `404` |
| GET | `/api/libros/buscar?termino=...` | ADMIN, USUARIO | `200 OK` |
| GET | `/api/libros/disponibles?categoria=...` | ADMIN, USUARIO | `200 OK` |
| POST | `/api/libros` | ADMIN | `201 Created` / `400` / `409` |
| PUT | `/api/libros/{id}` | ADMIN | `200 OK` / `400` / `404` |
| DELETE | `/api/libros/{id}` | ADMIN | `204 No Content` |

### 5.3 Préstamos — `/api/prestamos`

| Método | Ruta | Rol | Respuesta |
|---|---|---|---|
| GET | `/api/prestamos` | ADMIN | `200 OK` |
| GET | `/api/prestamos/mis-prestamos` | ADMIN, USUARIO | `200 OK` |
| GET | `/api/prestamos/vencidos` | ADMIN | `200 OK` |
| POST | `/api/prestamos` | ADMIN | `201 Created` / `400` / `404` |
| PATCH | `/api/prestamos/{id}/devolucion` | ADMIN | `200 OK` / `400` / `404` |

### 5.4 Usuarios y roles — `/api/usuarios` (solo ADMIN)

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/api/usuarios` | `200 OK` |
| GET | `/api/usuarios/{id}` | `200 OK` / `404` |
| GET | `/api/usuarios/por-rol?rol=ROLE_USUARIO` | `200 OK` |
| GET | `/api/usuarios/buscar?texto=...` | `200 OK` |
| PUT | `/api/usuarios/{id}/roles` | `200 OK` |
| PATCH | `/api/usuarios/{id}/estado?activo=true` | `200 OK` |

### 5.5 APIs externas — `/api/externo` (ADMIN, USUARIO)

| Método | Ruta | Servicio | Implementación |
|---|---|---|---|
| GET | `/api/externo/isbn/{isbn}` | Open Library Books | `RestTemplate` (síncrono) |
| GET | `/api/externo/buscar-libros?q=java` | Open Library Search | `WebClient` (`Mono`, asíncrono) |
| GET | `/api/externo/feriados/{anio}` | Nager.Date Perú | `RestTemplate` (síncrono) |

---

## 6. Validaciones y manejo centralizado de errores

Todas las peticiones usan DTOs (`record`) con **Bean Validation**: `@NotBlank`, `@NotNull`, `@Size`, `@Min`, `@FutureOrPresent`. El `GlobalExceptionHandler` (`@RestControllerAdvice`) traduce cada excepción a un JSON uniforme:

```json
{
  "timestamp": "2026-12-11T11:06:12.345",
  "status": 400,
  "error": "Bad Request",
  "message": "Error de validación en los datos enviados",
  "path": "/api/libros",
  "validationErrors": {
    "isbn": "El ISBN debe tener entre 10 y 20 caracteres",
    "titulo": "El título es obligatorio",
    "stockTotal": "El stock total debe ser al menos 1"
  }
}
```

| Excepción | Código | Mensaje de negocio |
|---|---|---|
| `MethodArgumentNotValidException` | 400 | Error de validación con detalle por campo |
| `BusinessRuleException` | 400 | ISBN duplicado, stock insuficiente, doble devolución, etc. |
| `ResourceNotFoundException` | 404 | Libro / préstamo / usuario no encontrado |
| `DataIntegrityViolationException` | 409 | Conflicto de integridad en la base de datos |
| `BadCredentialsException` | 401 | Credenciales inválidas |
| `AccessDeniedException` | 403 | El rol no tiene permisos |
| `Exception` | 500 | Error interno controlado |

### 6.1 Reglas de negocio transaccionales

- **Registrar préstamo:** valida usuario activo y stock disponible; descuenta `stock_disponible` y guarda el préstamo en una sola transacción (`@Transactional(rollbackFor = Exception.class)`).
- **Registrar devolución:** marca `fecha_devolucion_real`, cambia el estado a `DEVUELTO` y repone el stock; si el préstamo ya fue devuelto responde `400` sin alterar datos.
- **Actualizar libro:** impide fijar un `stock_total` menor a la cantidad de ejemplares actualmente prestados.

---

## 7. Pruebas y evidencias

### 7.1 Swagger UI (documentación interactiva)

**URL:** `http://localhost:8080/swagger-ui.html`

Catálogo completo con las 5 etiquetas y 24 operaciones:

![Catálogo Swagger UI](evidencias/01-swagger-catalogo.png)

**Login ADMIN desde Swagger — `200 OK`** (access token, refresh token, roles):

![Login ADMIN 200](evidencias/02-swagger-login-200.png)

**Configuración del token Bearer en Authorize:**

![Authorize](evidencias/03-swagger-authorize.png)

**Catálogo protegido consultado con JWT — `200 OK`:**

![Listar libros 200](evidencias/04-swagger-libros-200.png)

**Control de acceso: USUARIO intenta registrar un libro — `403 Forbidden`** con respuesta personalizada:

![403 por rol](evidencias/05-swagger-403-usuario.png)

**Validación de datos: campos vacíos y año inválido — `400 Bad Request`** con `validationErrors`:

![400 validación](evidencias/06-swagger-400-validacion.png)

**Préstamo transaccional registrado por ADMIN — `201 Created`:**

![Préstamo 201](evidencias/07-swagger-prestamo-201.png)

**Consumo de API externa (Open Library ISBN) — `200 OK`:**

![API externa 200](evidencias/08-swagger-api-externa-200.png)

### 7.2 Verificación automática de extremo a extremo

Script: `docs/verificar-api.ps1` — ejecuta 35 casos y genera `docs/evidencias-verificacion.md`.

```powershell
powershell -ExecutionPolicy Bypass -File docs\verificar-api.ps1
# PASS: 35  FAIL: 0  Total: 35
```

| Grupo | Casos | Resultado |
|---|---|---|
| Autenticación (login válido/ inválido, refresh, token manipulado, sin token) | 6 | ✅ |
| Libros (CRUD, `@Query`, validaciones, ISBN duplicado, 404) | 9 | ✅ |
| Préstamos y devoluciones (`@Transactional`, doble devolución, 403) | 8 | ✅ |
| Usuarios y roles (`@Query`, 403) | 6 | ✅ |
| APIs externas (3 servicios) | 3 | ✅ |
| Documentación (Swagger UI y OpenAPI) | 2 | ✅ |
| **Total** | **35** | **35 PASS / 0 FAIL** |

### 7.3 Pruebas unitarias

| Clase | Casos | Qué valida |
|---|---|---|
| `JwtServiceTest` | 4 | Claims del access token, diferencia ACCESS/REFRESH, token de otro usuario, expiración |
| `LibroServiceTest` | 5 | Stock inicial, ISBN duplicado, libro inexistente, reducción de stock bajo préstamo, recálculo de disponibilidad |

```powershell
.\mvnw.cmd test
# Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
```

**Resultado real en consola: 9 pruebas, 0 fallos y `BUILD SUCCESS`.**

![Salida de mvnw test](evidencias/19-maven-test-9-pass.png)

### 7.4 Evidencias de Postman

> Capturas tomadas por el equipo en la aplicación Postman (ver `docs/GUIA_CAPTURAS.md`).

| Evidencia | Archivo |
|---|---|
| Login ADMIN `200 OK` con tokens | `evidencias/09-postman-login-200.png` |
| USUARIO intenta crear libro `403 Forbidden` | `evidencias/10-postman-403.png` |
| Validación `400 Bad Request` con `validationErrors` | `evidencias/11-postman-400.png` |
| Préstamo `201 Created` y devolución `200 OK` | `evidencias/12-postman-prestamo.png` |
| Listado de préstamos con token ADMIN | `evidencias/13-postman-prestamos.png` |

### 7.5 Evidencias de la base de datos (MySQL Workbench)

> Capturas tomadas por el equipo en MySQL Workbench (ver `docs/GUIA_CAPTURAS.md`).

| Evidencia | Archivo |
|---|---|
| Diagrama EER generado por Workbench | `evidencias/14-mysql-eer.png` |
| Tablas y datos de `libros` | `evidencias/15-mysql-libros.png` |
| Tablas y datos de `usuarios`, `roles`, `usuario_roles` | `evidencias/16-mysql-usuarios.png` |
| Tablas y datos de `prestamos` (estado y fechas) | `evidencias/17-mysql-prestamos.png` |

---

## 8. Instalación y ejecución

### 8.1 Requisitos

- JDK 17 o superior
- MySQL Server 8.0 en `localhost:3307`
- Maven no es necesario: el proyecto incluye **Maven Wrapper**

### 8.2 Pasos

```powershell
# 1. Clonar el repositorio
git clone https://github.com/[usuario]/biblioteca-idat.git
cd biblioteca-idat

# 2. Crear la base de datos (opcional: la URL usa createDatabaseIfNotExist=true)
mysql -u root -p < database/schema.sql

# 3. Definir la contraseña local de MySQL (no se versiona)
$env:DB_PASSWORD = 'tu_contraseña_local'

# 4. Compilar y arrancar
powershell -ExecutionPolicy Bypass -File iniciar-local.ps1
```

### 8.3 URLs de trabajo

| Recurso | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Login | `POST http://localhost:8080/api/auth/login` |

### 8.4 Credenciales de prueba (seed automático)

| Rol | Correo | Contraseña |
|---|---|---|
| `ROLE_ADMIN` | `admin@idat.edu.pe` | `Admin123!` |
| `ROLE_USUARIO` | `usuario@idat.edu.pe` | `Usuario123!` |

---

## 9. Cumplimiento de la rúbrica (nivel SOBRESALIENTE)

| Criterio | Nivel sobresaliente exigido | Evidencia en el proyecto |
|---|---|---|
| **Configuración de la persistencia** | Relaciones complejas, consultas personalizadas y manejo preciso de excepciones de BD | `@ManyToMany` Usuario–Rol, `@OneToMany` Libro/Usuario–Prestamo, 6 `@Query`, `DataIntegrityViolationException → 409` |
| **Conexión a base de datos** | Modelo normalizado, validaciones complejas, DTOs y separación de capas | Entidades JPA + DTOs `record` con Bean Validation + `Service` + `Repository`; sin entidades expuestas |
| **Seguridad con JWT y roles** | JWT óptimo, refresh token, filtros personalizados | `JwtService` con access/refresh tipados, `JwtAuthenticationFilter` propio, rotación de token, protección de despacho asíncrono |
| **Control de acceso** | Segmentación por rol, respuestas personalizadas, lógica mantenible | `SecurityConfig` con reglas por ruta + `@PreAuthorize`; handlers JSON para 401 y 403; matriz de acceso documentada |
| **Documentación, pruebas y calidad** | README con instalación, pruebas detalladas, Postman/Swagger, ejemplos, código limpio | README con troubleshooting, colección Postman (19 requests), Swagger, 35 casos de integración, 9 pruebas unitarias, este informe con capturas |

**Puntaje esperado: 20 / 20.**

---

## 10. Conclusiones

1. La API cubre el ciclo completo de la biblioteca con operaciones transaccionales que preservan la consistencia del stock.
2. La seguridad sin estado con JWT y roles permite separar con precisión lo que puede hacer un administrador y lo que puede hacer un usuario.
3. La verificación automatizada (35 casos de integración y 9 pruebas unitarias) más las evidencias de Swagger, Postman y MySQL demuestran el funcionamiento real del sistema, no solo su implementación.
4. El proyecto queda preparado para despliegue y para futuras extensiones (notificaciones de vencimiento, reservas, reportes).

---

## Anexos

- `docs/evidencias-verificacion.md` — detalle de los 35 casos ejecutados con códigos y respuestas.
- `docs/GUIA_CAPTURAS.md` — guía para tomar las capturas de Postman, MySQL y GitHub.
- `postman/Biblioteca_IDAT.postman_collection.json` — colección importable.
- `docs/diagrama-er.html` — diagrama ER renderizable en el navegador.
- `database/schema.sql` — script de creación de la base de datos.
