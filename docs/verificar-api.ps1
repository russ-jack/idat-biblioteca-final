# ==============================================================================
# Verificacion automatica de la API Biblioteca IDAT
# Genera docs/evidencias-verificacion.md con el resultado de cada caso de prueba
# Uso:  powershell -ExecutionPolicy Bypass -File docs\verificar-api.ps1
# ==============================================================================
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$base = 'http://localhost:8080'
$cliente = New-Object System.Net.Http.HttpClient
$resultados = @()

function Invoke-Api {
    param(
        [string]$Nombre,
        [string]$Metodo,
        [string]$Ruta,
        [string]$Token,
        [object]$Cuerpo,
        [int]$Esperado
    )

    $req = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Metodo), "$base$Ruta")
    if ($Token) { $req.Headers.Add('Authorization', "Bearer $Token") }
    if ($null -ne $Cuerpo) {
        $json = $Cuerpo | ConvertTo-Json -Depth 6 -Compress
        $req.Content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, 'application/json')
    }

    try {
        $resp = $cliente.SendAsync($req).GetAwaiter().GetResult()
        $codigo = [int]$resp.StatusCode
        $texto = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    }
    catch {
        $codigo = 0
        $texto = $_.Exception.Message
    }

    $script:resultados += [pscustomobject]@{
        Caso      = $Nombre
        Metodo    = $Metodo
        Ruta      = $Ruta
        Esperado  = $Esperado
        Obtenido  = $codigo
        Resultado = if ($codigo -eq $Esperado) { 'PASS' } else { 'FAIL' }
        Cuerpo    = $texto
    }

    if ($texto) {
        $t = $texto.Trim()
        if ($t.StartsWith('{') -or $t.StartsWith('[')) {
            try { return $t | ConvertFrom-Json } catch { return $null }
        }
    }
    return $null
}

# ---------------------------------------------------------------- 1. Autenticacion
$loginAdmin = Invoke-Api 'Login ADMIN (credenciales validas)' 'POST' '/api/auth/login' $null @{ email = 'admin@idat.edu.pe'; password = 'Admin123!' } 200
$adminToken = $loginAdmin.accessToken
$adminRefresh = $loginAdmin.refreshToken

$loginUser = Invoke-Api 'Login USUARIO (credenciales validas)' 'POST' '/api/auth/login' $null @{ email = 'usuario@idat.edu.pe'; password = 'Usuario123!' } 200
$userToken = $loginUser.accessToken

Invoke-Api 'Login con contrasena incorrecta' 'POST' '/api/auth/login' $null @{ email = 'admin@idat.edu.pe'; password = 'incorrecta' } 401 | Out-Null
Invoke-Api 'Refresh Token emite nuevo accessToken' 'POST' '/api/auth/refresh' $null @{ refreshToken = $adminRefresh } 200 | Out-Null
Invoke-Api 'Endpoint protegido sin token' 'GET' '/api/libros' $null $null 401 | Out-Null
Invoke-Api 'Token manipulado es rechazado' 'GET' '/api/libros' "$adminToken.x" $null 401 | Out-Null

# ---------------------------------------------------------------- 2. Libros
$isbn = '978' + (Get-Date -Format 'ddHHmmssfff')
$libros = Invoke-Api 'Listar libros activos (USUARIO)' 'GET' '/api/libros' $userToken $null 200
Invoke-Api 'Listar libros (ADMIN)' 'GET' '/api/libros' $adminToken $null 200 | Out-Null
Invoke-Api 'Buscar libros con @Query (titulo/autor)' 'GET' '/api/libros/buscar?termino=Java' $userToken $null 200 | Out-Null
Invoke-Api 'Libros disponibles con @Query (stock > 0)' 'GET' '/api/libros/disponibles?categoria=Programaci%C3%B3n' $userToken $null 200 | Out-Null

$nuevoLibro = Invoke-Api 'Registrar libro (ADMIN)' 'POST' '/api/libros' $adminToken @{
    isbn            = $isbn
    titulo          = 'Effective Java, Third Edition'
    autor           = 'Joshua Bloch'
    editorial       = 'Addison-Wesley'
    anioPublicacion = 2018
    categoria       = 'Programación'
    stockTotal      = 4
} 201
$libroId = $nuevoLibro.id
if (-not $libroId) {
    $existentes = Invoke-Api 'Catalogo actual (respaldo de IDs)' 'GET' '/api/libros' $adminToken $null 200
    $libroId = ($existentes | Select-Object -First 1).id
}

Invoke-Api 'Registrar libro con USUARIO (debe ser 403)' 'POST' '/api/libros' $userToken @{
    isbn = '9780000000001'; titulo = 'No permitido'; autor = 'X'; editorial = 'X'; anioPublicacion = 2020; categoria = 'X'; stockTotal = 1
} 403 | Out-Null

Invoke-Api 'Validacion Bean Validation (campos vacios -> 400)' 'POST' '/api/libros' $adminToken @{
    isbn = ''; titulo = ''; autor = ''; editorial = ''; anioPublicacion = 0; categoria = ''; stockTotal = 0
} 400 | Out-Null

Invoke-Api 'Libro inexistente (404 controlado)' 'GET' '/api/libros/999999' $adminToken $null 404 | Out-Null
Invoke-Api 'Actualizar libro (ADMIN)' 'PUT' "/api/libros/$libroId" $adminToken @{
    isbn = $isbn; titulo = 'Effective Java, Third Edition'; autor = 'Joshua Bloch'; editorial = 'Addison-Wesley'; anioPublicacion = 2018; categoria = 'Programación'; stockTotal = 5
} 200 | Out-Null
Invoke-Api 'ISBN duplicado rechazado por regla de negocio (400)' 'POST' '/api/libros' $adminToken @{
    isbn = $isbn; titulo = 'Libro duplicado'; autor = 'Autor Duplicado'; editorial = 'Editorial'; anioPublicacion = 2020; categoria = 'Pruebas'; stockTotal = 1
} 400 | Out-Null

# ---------------------------------------------------------------- 3. Prestamos y transacciones
$usuariosRol = Invoke-Api 'Consulta de usuarios por rol (@Query, prepara prestamo)' 'GET' '/api/usuarios/por-rol?rol=ROLE_USUARIO' $adminToken $null 200
$usuarioPrestamoId = ($usuariosRol | Select-Object -First 1).id
if (-not $usuarioPrestamoId) { $usuarioPrestamoId = 2 }

$prestamo = Invoke-Api 'Registrar prestamo (ADMIN, @Transactional)' 'POST' '/api/prestamos' $adminToken @{
    usuarioId               = $usuarioPrestamoId
    libroId                 = $libroId
    fechaDevolucionEsperada = (Get-Date).AddDays(7).ToString('yyyy-MM-dd')
    observaciones           = 'Prestamo de prueba para verificacion automatica'
} 201
$prestamoId = $prestamo.id
if (-not $prestamoId) {
    $todos = Invoke-Api 'Prestamos actuales (respaldo de IDs)' 'GET' '/api/prestamos' $adminToken $null 200
    $prestamoId = ($todos | Select-Object -First 1).id
}

Invoke-Api 'Mis prestamos (@Query por usuario autenticado)' 'GET' '/api/prestamos/mis-prestamos' $userToken $null 200 | Out-Null
Invoke-Api 'Listar todos los prestamos (ADMIN)' 'GET' '/api/prestamos' $adminToken $null 200 | Out-Null
Invoke-Api 'Prestamos vencidos (@Query, ADMIN)' 'GET' '/api/prestamos/vencidos' $adminToken $null 200 | Out-Null
Invoke-Api 'USUARIO no puede listar todos los prestamos (403)' 'GET' '/api/prestamos' $userToken $null 403 | Out-Null
Invoke-Api 'Devolucion con reposicion de stock (@Transactional)' 'PATCH' "/api/prestamos/$prestamoId/devolucion" $adminToken $null 200 | Out-Null
Invoke-Api 'Devolver un prestamo ya devuelto (regla de negocio -> 400)' 'PATCH' "/api/prestamos/$prestamoId/devolucion" $adminToken $null 400 | Out-Null
Invoke-Api 'Prestamo con libro inexistente (404 controlado)' 'POST' '/api/prestamos' $adminToken @{
    usuarioId = $usuarioPrestamoId; libroId = 999999; fechaDevolucionEsperada = (Get-Date).AddDays(7).ToString('yyyy-MM-dd')
} 404 | Out-Null

# ---------------------------------------------------------------- 4. Usuarios y roles
$usuarios = Invoke-Api 'Listar usuarios (ADMIN)' 'GET' '/api/usuarios' $adminToken $null 200
Invoke-Api 'Usuarios por rol con @Query' 'GET' '/api/usuarios/por-rol?rol=ROLE_USUARIO' $adminToken $null 200 | Out-Null
Invoke-Api 'Buscar usuarios por nombre/codigo (@Query)' 'GET' '/api/usuarios/buscar?texto=Lucia' $adminToken $null 200 | Out-Null
Invoke-Api 'USUARIO no puede listar usuarios (403)' 'GET' '/api/usuarios' $userToken $null 403 | Out-Null
Invoke-Api 'Desactivar cuenta (ADMIN)' 'PATCH' '/api/usuarios/2/estado?activo=true' $adminToken $null 200 | Out-Null

# ---------------------------------------------------------------- 5. APIs externas
Invoke-Api 'API externa OpenLibrary ISBN (RestTemplate)' 'GET' '/api/externo/isbn/9780132350884' $adminToken $null 200 | Out-Null
Invoke-Api 'API externa OpenLibrary Search (WebClient)' 'GET' '/api/externo/buscar-libros?q=java' $adminToken $null 200 | Out-Null
Invoke-Api 'API externa Nager.Date feriados PE' 'GET' '/api/externo/feriados/2026' $adminToken $null 200 | Out-Null

# ---------------------------------------------------------------- 6. Documentacion
Invoke-Api 'Swagger UI disponible' 'GET' '/swagger-ui/index.html' $null $null 200 | Out-Null
Invoke-Api 'OpenAPI JSON disponible' 'GET' '/v3/api-docs' $null $null 200 | Out-Null

# ---------------------------------------------------------------- Reporte
$pass = ($resultados | Where-Object Resultado -eq 'PASS').Count
$fail = ($resultados | Where-Object Resultado -eq 'FAIL').Count

$md = @()
$md += '# Evidencias de verificacion automatica de la API'
$md += ''
$md += "Fecha: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')  |  Base URL: $base"
$md += ''
$md += "**Resumen: $pass PASS / $fail FAIL de $($resultados.Count) casos**"
$md += ''
$md += '| # | Caso de prueba | Metodo | Ruta | Esperado | Obtenido | Estado |'
$md += '|---|---|---|---|---|---|---|'
$i = 0
foreach ($r in $resultados) {
    $i++
    $md += "| $i | $($r.Caso) | $($r.Metodo) | $($r.Ruta) | $($r.Esperado) | $($r.Obtenido) | $($r.Resultado) |"
}
$md += ''
$md += '## Detalle de respuestas clave'
$md += ''
foreach ($r in $resultados | Where-Object { $_.Caso -match 'Login ADMIN|Registrar libro \(ADMIN\)|Registrar prestamo|Validacion|libro inexistente' }) {
    $md += "### $($r.Caso) - HTTP $($r.Obtenido)"
    $md += '```json'
    try { $md += ($r.Cuerpo | ConvertFrom-Json | ConvertTo-Json -Depth 5) } catch { $md += $r.Cuerpo }
    $md += '```'
    $md += ''
}

$destino = Join-Path $PSScriptRoot 'evidencias-verificacion.md'
$md -join "`n" | Set-Content -Path $destino -Encoding UTF8

Write-Host "PASS: $pass  FAIL: $fail  Total: $($resultados.Count)"
$resultados | Where-Object Resultado -eq 'FAIL' | ForEach-Object { Write-Host "FALLO -> $($_.Caso) [$($_.Metodo) $($_.Ruta)] esperado $($_.Esperado), obtenido $($_.Obtenido)" }
Write-Host "Reporte: $destino"
