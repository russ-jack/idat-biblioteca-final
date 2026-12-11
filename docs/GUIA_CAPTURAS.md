# Guía de capturas para el informe

Esta guía indica **exactamente qué capturar, con qué datos y con qué nombre de archivo**, para completar las evidencias que faltan en `docs/INFORME_TECNICO.md`. Guarda todas las imágenes en:

```
docs/evidencias/
```

---

## 1. Postman (5 capturas)

### Preparación

1. Abre Postman → **Import** → selecciona `postman/Biblioteca_IDAT.postman_collection.json`.
2. Abre la colección → pestaña **Variables** y confirma:
   - `baseUrl` = `http://localhost:8080`
3. Ejecuta **primero** `1. Autenticación (JWT) → Login ADMIN`. El script de la colección guarda `adminToken`.
4. Ejecuta `Login USUARIO`. Se guarda `usuarioToken`.

> La API debe estar corriendo (`iniciar-local.ps1`). Si ves `ECONNREFUSED`, la API no está levantada.

### Captura 09 — Login ADMIN 200

- Request: `Login ADMIN`
- Verifica: **Status 200 OK**, tiempo y tamaño visibles.
- Que se lea el body con `accessToken`, `refreshToken`, `roles: ["ROLE_ADMIN"]`.
- Guardar como: `09-postman-login-200.png`

### Captura 10 — 403 Forbidden

- Request: `2. Libros (Catálogo) → Prueba 403 Forbidden (USUARIO intenta crear libro)`
- Antes confirma que la pestaña **Authorization** usa `{{usuarioToken}}`.
- Verifica: **403 Forbidden** y mensaje `"Acceso denegado: tu rol no tiene permisos para este recurso"`.
- Guardar como: `10-postman-403.png`

### Captura 11 — 400 validación

- Request: `Registrar libro (Solo ADMIN)` con `{{adminToken}}`.
- Body (JSON) con campos vacíos:

```json
{
  "isbn": "",
  "titulo": "",
  "autor": "",
  "editorial": "",
  "anioPublicacion": 0,
  "categoria": "",
  "stockTotal": 0
}
```

- Verifica: **400 Bad Request** y el objeto `validationErrors` con un mensaje por campo.
- Guardar como: `11-postman-400.png`

### Captura 12 — Préstamo 201 y devolución 200

- Request: `3. Préstamos y Devoluciones → Registrar Préstamo (@Transactional - Solo ADMIN)`
- Body de ejemplo (ajusta `libroId` a un libro con stock):

```json
{
  "usuarioId": 2,
  "libroId": 1,
  "fechaDevolucionEsperada": "2026-12-20",
  "observaciones": "Préstamo de evidencia"
}
```

- Verifica: **201 Created** con `estado: "ACTIVO"`.
- Luego `Registrar Devolución` con el `id` devuelto → **200 OK** y `estado: "DEVUELTO"`.
- Guardar como: `12-postman-prestamo.png`

### Captura 13 — Listado de préstamos (ADMIN)

- Request: `GET /api/prestamos` con `{{adminToken}}`
- Verifica: **200 OK** y el arreglo de préstamos.
- Guardar como: `13-postman-prestamos.png`

> **Tip:** activa el panel inferior (Body → Pretty) y haz la ventana suficientemente alta para que se vea **Status + Body + Authorization** en la misma captura. Esa es la evidencia que evalúa el docente.

---

## 1.5 Consola — `mvnw test` (ya incluida)

**Archivo listo:** `evidencias/19-maven-test-9-pass.png`

Es la captura real de la ventana de consola ejecutando las pruebas: muestra `Tests run: 9, Failures: 0, Errors: 0` y `BUILD SUCCESS`.

Si tu docente pide regenerarla en tu máquina:

```powershell
cd C:\Users\User\Documents\Jakyri\idat-biblioteca-final
$env:JAVA_HOME = 'C:\Users\User\.jdks\jdk-25.0.5.1+2'
.\mvnw.cmd test
```

Cuando termine, captura la ventana con **Win + Shift + S** y guarda la imagen como `docs/evidencias/19-maven-test-9-pass.png`.

---

## 2. MySQL Workbench (4 capturas)

### Preparación

1. Abre MySQL Workbench → conexión **Mysql@localhost:3307** → usuario `root`.
2. En el panel izquierdo, expande el esquema `biblioteca_idat` → **Tables**.
3. Abre una pestaña de query (`File → New Query Tab`).

### Captura 14 — Diagrama EER

1. Menú **Database → Reverse Engineer…**
2. Stored Connection: tu conexión local → **Next** → esquema `biblioteca_idat` → **Next** → **Execute**.
3. Se genera el modelo EER con las 5 tablas y sus relaciones.
4. Ajusta el zoom para que se vean todas las tablas y captura.
5. Guardar como: `14-mysql-eer.png`

### Captura 15 — Tabla libros con datos

```sql
USE biblioteca_idat;
SELECT id, isbn, titulo, autor, categoria, stock_total, stock_disponible, activo
FROM libros
ORDER BY id;
```

- Captura mostrando el resultado (y de ser posible el esquema con `Tables` expandido).
- Guardar como: `15-mysql-libros.png`

### Captura 16 — Usuarios, roles y relación N:M

```sql
SELECT u.id, u.codigo_universitario,
       CONCAT(u.nombres, ' ', u.apellidos) AS nombre_completo,
       u.email, u.activo, GROUP_CONCAT(r.nombre) AS roles
FROM usuarios u
LEFT JOIN usuario_roles ur ON ur.usuario_id = u.id
LEFT JOIN roles r ON r.id = ur.rol_id
GROUP BY u.id, u.codigo_universitario, u.nombres, u.apellidos, u.email, u.activo;
```

- Guardar como: `16-mysql-usuarios.png`

### Captura 17 — Préstamos con estado y fechas

```sql
SELECT p.id, p.usuario_id, p.libro_id, p.fecha_prestamo,
       p.fecha_devolucion_esperada, p.fecha_devolucion_real, p.estado
FROM prestamos p
ORDER BY p.id;
```

- Guardar como: `17-mysql-prestamos.png`

> También sirve una captura del panel **Schema Inspector** mostrando `roles`, `usuarios`, `usuario_roles`, `libros`, `prestamos`.

---

## 3. GitHub (1 captura o enlace)

El entregable exige el repositorio con permiso de lectura para el docente.

```powershell
cd C:\Users\User\Documents\Jakyri\idat-biblioteca-final
git init
git add .
git commit -m "Proyecto final: API Biblioteca IDAT con JWT, JPA y MySQL"
git branch -M main
git remote add origin https://github.com/[usuario]/biblioteca-idat.git
git push -u origin main
```

Luego, en GitHub:
1. **Settings → General → Danger Zone → Change visibility** → público (o invitar al docente como **Read** en Settings → Collaborators).
2. Captura la página principal del repositorio con el README renderizado.
3. Guardar como: `18-github-repositorio.png`

Reemplaza `[usuario]` en el informe (`INFORME_TECNICO.md`, sección de portada) por tu usuario real.

---

## 4. Exportar el informe a PDF

El informe está en `docs/INFORME_TECNICO.md` y usa rutas relativas a `docs/evidencias/`.

**Opción A — VS Code (recomendada):**
1. Instala la extensión **Markdown PDF** (`yzane.markdown-pdf`).
2. Abre `INFORME_TECNICO.md` → `Ctrl+Shift+P` → **Markdown PDF: Export (pdf)**.
3. Verifica que las imágenes se vean (deben estar en `docs/evidencias/`).

**Opción B — Navegador:**
1. Abre el informe en un visor Markdown (Typora, MarkText o GitHub).
2. Imprime con `Ctrl+P` → **Guardar como PDF** (márgenes: predeterminados, escalar: 100 %).

**Antes de exportar:**
- [ ] Reemplazar `[Integrante 1/2/3]` por los nombres reales.
- [ ] Reemplazar `[usuario]` por el usuario de GitHub.
- [ ] Confirmar que las capturas 09 a 18 existen en `docs/evidencias/`.
- [ ] Revisar que la fecha de portada sea la de entrega.

---

## 5. Checklist final

- [ ] API corriendo y verificada (`docs/verificar-api.ps1` → 35 PASS)
- [ ] Pruebas unitarias (`.\mvnw.cmd test` → 9 PASS)
- [x] Captura de `mvnw test` en consola (`19-maven-test-9-pass.png`)
- [ ] Capturas Swagger 01 a 08 (ya incluidas)
- [ ] Captura del diagrama ER (ya incluida: `00-diagrama-er.png`)
- [ ] Capturas Postman 09 a 13
- [ ] Capturas MySQL 14 a 17
- [ ] Captura GitHub 18
- [ ] Informe exportado a PDF
- [ ] Un solo integrante sube el PDF a EVA
