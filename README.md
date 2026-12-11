# API RESTful - Gestión Integral de Biblioteca Universitaria (IDAT)

Proyecto desarrollado con **Java 17**, **Spring Boot 3.2.4**, **Spring Data JPA / Hibernate**, **MySQL 8.0**, **Spring Security + JWT** y **Swagger / OpenAPI 3** para la Evaluación Final de *Desarrollo de los Componentes del Negocio*.

---

## 1. Arquitectura y Cumplimiento de Requisitos

| Requisito | Implementación en el Proyecto |
| :--- | :--- |
| **Base de Datos Relacional** | MySQL 8.0 (`biblioteca_idat`) con script `database/schema.sql` |
| **Entidades y Relaciones** | `Usuario` ↔ `Rol` (`@ManyToMany`), `Usuario` → `Prestamo` (`@OneToMany`), `Libro` → `Prestamo` (`@OneToMany`) |
| **Persistencia y `@Query`** | 6 consultas JPQL personalizadas (2 por integrante) en `UsuarioRepository`, `LibroRepository` y `PrestamoRepository` |
| **Transacciones** | `@Transactional(rollbackFor = Exception.class)` en `PrestamoService` (registro de préstamo y devolución atómica de stock) |
| **Seguridad JWT (Stateless)** | Access Token + Refresh Token (`JwtService`), filtro `JwtAuthenticationFilter` y `SecurityFilterChain` |
| **Autorización por Roles** | `ROLE_ADMIN` y `ROLE_USUARIO` con `@PreAuthorize` en controladores y reglas por ruta |
| **APIs Externas (3 servicios)** | 1) OpenLibrary ISBN (`RestTemplate` síncrono), 2) OpenLibrary Search (`WebClient` asíncrono), 3) Nager.Date Feriados PE (`RestTemplate` síncrono) |
| **Validaciones y Errores** | Bean Validation (`@Valid`, `@NotBlank`, `@Size`, `@Min`) + `GlobalExceptionHandler` (`@RestControllerAdvice`) |
| **Documentación y Pruebas** | Swagger UI (`/swagger-ui.html`) y colección Postman (`postman/Biblioteca_IDAT.postman_collection.json`) |

---

## 2. Diagrama Entidad-Relación (ER)

```mermaid
erDiagram
    ROLES {
        bigint id PK
        varchar nombre UK
        varchar descripcion
    }
    USUARIOS {
        bigint id PK
        varchar codigo_universitario UK
        varchar nombres
        varchar apellidos
        varchar email UK
        varchar password
        boolean activo
        datetime fecha_registro
    }
    USUARIO_ROLES {
        bigint usuario_id PK, FK
        bigint rol_id PK, FK
    }
    LIBROS {
        bigint id PK
        varchar isbn UK
        varchar titulo
        varchar autor
        varchar editorial
        int anio_publicacion
        varchar categoria
        int stock_total
        int stock_disponible
        boolean activo
        datetime fecha_creacion
    }
    PRESTAMOS {
        bigint id PK
        bigint usuario_id FK
        bigint libro_id FK
        date fecha_prestamo
        date fecha_devolucion_esperada
        date fecha_devolucion_real
        varchar estado
        varchar observaciones
    }

    USUARIOS ||--o{ USUARIO_ROLES : "tiene"
    ROLES ||--o{ USUARIO_ROLES : "asignado_a"
    USUARIOS ||--o{ PRESTAMOS : "solicita"
    LIBROS ||--o{ PRESTAMOS : "se_presta_en"
```

---

## 3. Instalación y Ejecución

### Requisitos previos
- **Java JDK 17** o superior
- **Maven 3.8+** (el proyecto incluye **Maven Wrapper**, no necesitas instalarlo)
- **MySQL Server 8.0** ejecutándose en `localhost:3307` (instancia local del equipo)
  - Usuario `root`, contraseña definida en la variable de entorno `DB_PASSWORD`

### Pasos
1. **Crear la base de datos en MySQL** (opcional, la URL incluye `createDatabaseIfNotExist=true`):
   Ejecutar el script `database/schema.sql` en MySQL Workbench o CLI.
2. **Configurar credenciales de MySQL** con variables de entorno (nunca escribas la contraseña en el repositorio):
   ```powershell
   $env:DB_PASSWORD = 'tu_contraseña_local'
   ```
   El puerto y la base se configuran en `src/main/resources/application.properties`
   (`jdbc:mysql://localhost:3307/biblioteca_idat`).
3. **Ejecutar el proyecto** (script incluido que detecta el JDK, valida MySQL y compila):
   ```powershell
   powershell -ExecutionPolicy Bypass -File iniciar-local.ps1
   ```
   Alternativa manual:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. **Abrir Swagger UI**:
   - URL: `http://localhost:8080/swagger-ui.html`
   - OpenAPI JSON: `http://localhost:8080/v3/api-docs`
5. **Importar Postman**: `postman/Biblioteca_IDAT.postman_collection.json`
   (variable `baseUrl = http://localhost:8080`).

### Solución de problemas

| Síntoma | Causa | Solución |
| :--- | :--- | :--- |
| `connect ECONNREFUSED 127.0.0.1:8080` en Postman | La API no está corriendo | Ejecutar `iniciar-local.ps1` y esperar el mensaje "API en línea" |
| `Access denied for user 'root'@'localhost'` | Contraseña de MySQL incorrecta | Definir `$env:DB_PASSWORD` antes de arrancar |
| `Communications link failure` | MySQL no escucha en 3307 | Iniciar el servicio `MySQL80` (`net start MySQL80`) |
| `Non-parseable POM` | `pom.xml` con etiquetas mal cerradas | Validar el XML antes de compilar |

---

## 4. Credenciales de Prueba (Seed Automático)

Al iniciar la aplicación, `DataInitializer` crea automáticamente:

| Rol | Correo | Contraseña |
| :--- | :--- | :--- |
| `ROLE_ADMIN` | `admin@idat.edu.pe` | `Admin123!` |
| `ROLE_USUARIO` | `usuario@idat.edu.pe` | `Usuario123!` |

---

## 5. Catálogo de Endpoints Principales

### Autenticación (`/api/auth`) — Público
- `POST /api/auth/register` — Registra un nuevo `ROLE_USUARIO`
- `POST /api/auth/login` — Devuelve `accessToken` y `refreshToken`
- `POST /api/auth/refresh` — Renueva el `accessToken`

### Libros (`/api/libros`)
- `GET /api/libros` (`ADMIN`, `USUARIO`) — Lista libros activos
- `GET /api/libros/{id}` (`ADMIN`, `USUARIO`) — Obtiene libro por ID
- `GET /api/libros/buscar?termino=...` (`ADMIN`, `USUARIO`) — `@Query` por título o autor
- `GET /api/libros/disponibles?categoria=...` (`ADMIN`, `USUARIO`) — `@Query` con stock > 0
- `POST /api/libros` (`ADMIN`) — Registra nuevo libro
- `PUT /api/libros/{id}` (`ADMIN`) — Actualiza libro
- `DELETE /api/libros/{id}` (`ADMIN`) — Eliminación lógica

### Préstamos y Devoluciones (`/api/prestamos`)
- `GET /api/prestamos` (`ADMIN`) — Lista todos los préstamos
- `GET /api/prestamos/mis-prestamos` (`ADMIN`, `USUARIO`) — `@Query` historial del usuario autenticado
- `GET /api/prestamos/vencidos` (`ADMIN`) — `@Query` préstamos activos vencidos
- `POST /api/prestamos` (`ADMIN`) — `@Transactional` registra préstamo y descuenta stock
- `PATCH /api/prestamos/{id}/devolucion` (`ADMIN`) — `@Transactional` registra devolución y repone stock

### Usuarios (`/api/usuarios`) — Solo `ADMIN`
- `GET /api/usuarios` — Lista todos los usuarios
- `GET /api/usuarios/por-rol?rol=ROLE_USUARIO` — `@Query` filtra por rol
- `GET /api/usuarios/buscar?texto=...` — `@Query` busca por nombre o código
- `PUT /api/usuarios/{id}/roles` — Actualiza roles
- `PATCH /api/usuarios/{id}/estado?activo=true|false` — Activa/desactiva cuenta

### APIs Externas (`/api/externo`) — `ADMIN`, `USUARIO`
- `GET /api/externo/isbn/{isbn}` — Open Library Books API (`RestTemplate` síncrono)
- `GET /api/externo/buscar-libros?q=java` — Open Library Search API (`WebClient` asíncrono)
- `GET /api/externo/feriados/{anio}` — Nager.Date Feriados Perú (`RestTemplate` síncrono)

---

## 6. Ejemplos de Entrada y Salida (JSON)

### `POST /api/auth/login`
**Request:**
```json
{
  "email": "admin@idat.edu.pe",
  "password": "Admin123!"
}
```
**Response (`200 OK`):**
```json
{
  "tokenType": "Bearer",
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresInMs": 3600000,
  "email": "admin@idat.edu.pe",
  "nombreCompleto": "Carlos Mendoza Quispe",
  "roles": ["ROLE_ADMIN"]
}
```

### `POST /api/prestamos`
**Request:**
```json
{
  "usuarioId": 2,
  "libroId": 1,
  "fechaDevolucionEsperada": "2026-12-20",
  "observaciones": "Préstamo regular de 7 días"
}
```
**Response (`201 Created`):**
```json
{
  "id": 1,
  "usuarioId": 2,
  "usuarioNombreCompleto": "Lucia Torres Paredes",
  "usuarioEmail": "usuario@idat.edu.pe",
  "libroId": 1,
  "libroTitulo": "Clean Code: A Handbook of Agile Software Craftsmanship",
  "libroIsbn": "9780132350884",
  "fechaPrestamo": "2026-12-09",
  "fechaDevolucionEsperada": "2026-12-20",
  "fechaDevolucionReal": null,
  "estado": "ACTIVO",
  "observaciones": "Préstamo regular de 7 días"
}
```

---

## 7. Pruebas en Postman
Importa el archivo `postman/Biblioteca_IDAT.postman_collection.json` en Postman. Al ejecutar **Login ADMIN** o **Login USUARIO**, los scripts de prueba guardan automáticamente los tokens JWT en las variables de la colección (`adminToken`, `usuarioToken`, `refreshToken`) para que puedas probar inmediatamente todos los endpoints protegidos y las respuestas `401 Unauthorized` / `403 Forbidden`.

---

## 8. Evidencias de verificación automática

La API se verificó de extremo a extremo con el script `docs/verificar-api.ps1`, que ejecuta 35 casos de prueba (autenticación, validaciones, roles, transacciones, APIs externas y documentación) y genera el reporte `docs/evidencias-verificacion.md`.

```powershell
powershell -ExecutionPolicy Bypass -File docs\verificar-api.ps1
```

Resultado obtenido: **35 PASS / 0 FAIL**.

| Evidencia | Archivo |
| :--- | :--- |
| Reporte de casos y respuestas | `docs/evidencias-verificacion.md` |
| Swagger UI cargado | `docs/evidencias/01-swagger-catalogo.png` |
| Login ADMIN desde Swagger (200) | `docs/evidencias/02-swagger-login-200.png` |
| Token JWT configurado en Authorize | `docs/evidencias/03-swagger-authorize.png` |
| Catálogo protegido consultado (200) | `docs/evidencias/04-swagger-libros-200.png` |

Casos cubiertos: login válido/inválido, refresh token, token manipulado, `401` sin token, `403` por rol, validaciones Bean Validation, ISBN duplicado, libro/préstamo inexistente, préstamo y devolución transaccionales, doble devolución, 6 consultas `@Query`, 3 APIs externas y disponibilidad de Swagger/OpenAPI.

### Pruebas unitarias (JUnit 5 + Mockito)

```powershell
.\mvnw.cmd test
```

| Clase | Casos | Cobertura funcional |
| :--- | :--- | :--- |
| `JwtServiceTest` | 4 | Emisión de Access/Refresh Token, claims, tipo de token y validación cruzada entre usuarios |
| `LibroServiceTest` | 5 | Registro con stock inicial, ISBN duplicado, libro inexistente, reducción de stock bajo préstamo y recálculo de disponibilidad |

Resultado: **9 tests ejecutados, 0 fallos**.

![Salida de mvnw test](docs/evidencias/19-maven-test-9-pass.png)

---

## 9. Documentación del proyecto

| Documento | Descripción |
| :--- | :--- |
| `docs/INFORME_TECNICO.pdf` | Informe técnico final (25 páginas, listo para EVA) |
| `docs/INFORME_TECNICO.md` | Fuente editable del informe |
| `docs/GUIA_CAPTURAS.md` | Guía de capturas de Postman, MySQL Workbench y GitHub |
| `docs/evidencias/` | Capturas de Swagger UI y diagrama ER |
| `docs/diagrama-er.html` | Diagrama entidad-relación renderizable |
| `docs/generar-pdf.py` | Regenera el PDF del informe |

Para regenerar el PDF después de editar el informe:

```powershell
pip install markdown
python docs\generar-pdf.py
```