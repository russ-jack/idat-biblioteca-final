# Evidencias de verificacion automatica de la API

Fecha: 2026-12-11 10:51:08  |  Base URL: http://localhost:8080

**Resumen: 35 PASS / 0 FAIL de 35 casos**

| # | Caso de prueba | Metodo | Ruta | Esperado | Obtenido | Estado |
|---|---|---|---|---|---|---|
| 1 | Login ADMIN (credenciales validas) | POST | /api/auth/login | 200 | 200 | PASS |
| 2 | Login USUARIO (credenciales validas) | POST | /api/auth/login | 200 | 200 | PASS |
| 3 | Login con contrasena incorrecta | POST | /api/auth/login | 401 | 401 | PASS |
| 4 | Refresh Token emite nuevo accessToken | POST | /api/auth/refresh | 200 | 200 | PASS |
| 5 | Endpoint protegido sin token | GET | /api/libros | 401 | 401 | PASS |
| 6 | Token manipulado es rechazado | GET | /api/libros | 401 | 401 | PASS |
| 7 | Listar libros activos (USUARIO) | GET | /api/libros | 200 | 200 | PASS |
| 8 | Listar libros (ADMIN) | GET | /api/libros | 200 | 200 | PASS |
| 9 | Buscar libros con @Query (titulo/autor) | GET | /api/libros/buscar?termino=Java | 200 | 200 | PASS |
| 10 | Libros disponibles con @Query (stock > 0) | GET | /api/libros/disponibles?categoria=Programaci%C3%B3n | 200 | 200 | PASS |
| 11 | Registrar libro (ADMIN) | POST | /api/libros | 201 | 201 | PASS |
| 12 | Registrar libro con USUARIO (debe ser 403) | POST | /api/libros | 403 | 403 | PASS |
| 13 | Validacion Bean Validation (campos vacios -> 400) | POST | /api/libros | 400 | 400 | PASS |
| 14 | Libro inexistente (404 controlado) | GET | /api/libros/999999 | 404 | 404 | PASS |
| 15 | Actualizar libro (ADMIN) | PUT | /api/libros/5 | 200 | 200 | PASS |
| 16 | ISBN duplicado rechazado por regla de negocio (400) | POST | /api/libros | 400 | 400 | PASS |
| 17 | Consulta de usuarios por rol (@Query, prepara prestamo) | GET | /api/usuarios/por-rol?rol=ROLE_USUARIO | 200 | 200 | PASS |
| 18 | Registrar prestamo (ADMIN, @Transactional) | POST | /api/prestamos | 201 | 201 | PASS |
| 19 | Mis prestamos (@Query por usuario autenticado) | GET | /api/prestamos/mis-prestamos | 200 | 200 | PASS |
| 20 | Listar todos los prestamos (ADMIN) | GET | /api/prestamos | 200 | 200 | PASS |
| 21 | Prestamos vencidos (@Query, ADMIN) | GET | /api/prestamos/vencidos | 200 | 200 | PASS |
| 22 | USUARIO no puede listar todos los prestamos (403) | GET | /api/prestamos | 403 | 403 | PASS |
| 23 | Devolucion con reposicion de stock (@Transactional) | PATCH | /api/prestamos/2/devolucion | 200 | 200 | PASS |
| 24 | Devolver un prestamo ya devuelto (regla de negocio -> 400) | PATCH | /api/prestamos/2/devolucion | 400 | 400 | PASS |
| 25 | Prestamo con libro inexistente (404 controlado) | POST | /api/prestamos | 404 | 404 | PASS |
| 26 | Listar usuarios (ADMIN) | GET | /api/usuarios | 200 | 200 | PASS |
| 27 | Usuarios por rol con @Query | GET | /api/usuarios/por-rol?rol=ROLE_USUARIO | 200 | 200 | PASS |
| 28 | Buscar usuarios por nombre/codigo (@Query) | GET | /api/usuarios/buscar?texto=Lucia | 200 | 200 | PASS |
| 29 | USUARIO no puede listar usuarios (403) | GET | /api/usuarios | 403 | 403 | PASS |
| 30 | Desactivar cuenta (ADMIN) | PATCH | /api/usuarios/2/estado?activo=true | 200 | 200 | PASS |
| 31 | API externa OpenLibrary ISBN (RestTemplate) | GET | /api/externo/isbn/9780132350884 | 200 | 200 | PASS |
| 32 | API externa OpenLibrary Search (WebClient) | GET | /api/externo/buscar-libros?q=java | 200 | 200 | PASS |
| 33 | API externa Nager.Date feriados PE | GET | /api/externo/feriados/2026 | 200 | 200 | PASS |
| 34 | Swagger UI disponible | GET | /swagger-ui/index.html | 200 | 200 | PASS |
| 35 | OpenAPI JSON disponible | GET | /v3/api-docs | 200 | 200 | PASS |

## Detalle de respuestas clave

### Login ADMIN (credenciales validas) - HTTP 200
```json
{
    "tokenType":  "Bearer",
    "accessToken":  "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJhZG1pbkBpZGF0LmVkdS5wZSIsInJvbGVzIjpbIlJPTEVfQURNSU4iXSwidHlwZSI6IkFDQ0VTUyIsImlhdCI6MTc5NzAwNDI2MiwiZXhwIjoxNzk3MDA3ODYyfQ.KCRq97QtrCaRwmZFjajkELDDQm2S5bq9Io_B8dPOflZ9dFtRIdPCVK2gLcOobzUC",
    "refreshToken":  "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiJhZG1pbkBpZGF0LmVkdS5wZSIsInR5cGUiOiJSRUZSRVNIIiwiaWF0IjoxNzk3MDA0MjYyLCJleHAiOjE3OTc2MDkwNjJ9.rcNcranyJ-iyjQ55-9POIvmonCtxSaQMTPm2CiBE8aTa0v0IEXo7oWeDSt85cLtL",
    "expiresInMs":  3600000,
    "email":  "admin@idat.edu.pe",
    "nombreCompleto":  "Carlos Mendoza Quispe",
    "roles":  [
                  "ROLE_ADMIN"
              ]
}
```

### Registrar libro (ADMIN) - HTTP 201
```json
{
    "id":  5,
    "isbn":  "97811105102978",
    "titulo":  "Effective Java, Third Edition",
    "autor":  "Joshua Bloch",
    "editorial":  "Addison-Wesley",
    "anioPublicacion":  2018,
    "categoria":  "Programación",
    "stockTotal":  4,
    "stockDisponible":  4,
    "activo":  true,
    "fechaCreacion":  "2026-12-11T10:51:03.1011202"
}
```

### Validacion Bean Validation (campos vacios -> 400) - HTTP 400
```json
{
    "timestamp":  "2026-12-11T10:51:03.166589600",
    "status":  400,
    "error":  "Bad Request",
    "message":  "Error de validación en los datos enviados",
    "path":  "/api/libros",
    "validationErrors":  {
                             "titulo":  "El título debe tener entre 2 y 180 caracteres",
                             "autor":  "El autor debe tener entre 2 y 120 caracteres",
                             "stockTotal":  "El stock total debe ser al menos 1",
                             "editorial":  "La editorial es obligatoria",
                             "isbn":  "El ISBN es obligatorio",
                             "categoria":  "La categoría es obligatoria",
                             "anioPublicacion":  "El año de publicación debe ser mayor o igual a 1450"
                         }
}
```

### Libro inexistente (404 controlado) - HTTP 404
```json
{
    "timestamp":  "2026-12-11T10:51:03.190711700",
    "status":  404,
    "error":  "Not Found",
    "message":  "Libro no encontrado con ID: 999999",
    "path":  "/api/libros/999999"
}
```

### Registrar prestamo (ADMIN, @Transactional) - HTTP 201
```json
{
    "id":  2,
    "usuarioId":  2,
    "usuarioNombreCompleto":  "Lucia Torres Paredes",
    "usuarioEmail":  "usuario@idat.edu.pe",
    "libroId":  5,
    "libroTitulo":  "Effective Java, Third Edition",
    "libroIsbn":  "97811105102978",
    "fechaPrestamo":  "2026-12-11",
    "fechaDevolucionEsperada":  "2026-12-18",
    "fechaDevolucionReal":  null,
    "estado":  "ACTIVO",
    "observaciones":  "Prestamo de prueba para verificacion automatica"
}
```

### Prestamo con libro inexistente (404 controlado) - HTTP 404
```json
{
    "timestamp":  "2026-12-11T10:51:03.432479800",
    "status":  404,
    "error":  "Not Found",
    "message":  "Libro no encontrado con ID: 999999",
    "path":  "/api/prestamos"
}
```

