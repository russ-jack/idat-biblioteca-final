# ==============================================================================
# Arranque local de la API Biblioteca IDAT
# 1) Detecta un JDK (JAVA_HOME, %USERPROFILE%\.jdks, o instala uno con winget)
# 2) Pide la contrasena de MySQL si no existe la variable DB_PASSWORD
# 3) Compila con Maven Wrapper y levanta la API en http://localhost:8080
# Uso:  powershell -ExecutionPolicy Bypass -File iniciar-local.ps1
# ==============================================================================
$ErrorActionPreference = 'Stop'
Set-Location -Path $PSScriptRoot

# ---------------------------------------------------------------- 1. JDK
function Find-Jdk {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        return $env:JAVA_HOME
    }
    $candidatos = @()
    if (Test-Path "$env:USERPROFILE\.jdks") {
        $candidatos += Get-ChildItem "$env:USERPROFILE\.jdks" -Directory | Sort-Object Name -Descending
    }
    $candidatos += @(
        'C:\Program Files\Eclipse Adoptium\jdk-17',
        'C:\Program Files\Java\jdk-17',
        'C:\Program Files\Microsoft\jdk-17'
    )
    foreach ($c in $candidatos) {
        $ruta = if ($c -is [System.IO.DirectoryInfo]) { $c.FullName } else { $c }
        if (Test-Path (Join-Path $ruta 'bin\javac.exe')) { return $ruta }
    }
    return $null
}

$jdk = Find-Jdk
if (-not $jdk) {
    Write-Host 'No se encontro un JDK. Instala Temurin 17 LTS y vuelve a ejecutar este script:' -ForegroundColor Yellow
    Write-Host '  winget install EclipseAdoptium.Temurin.17.JDK' -ForegroundColor Yellow
    exit 1
}
$env:JAVA_HOME = $jdk
Write-Host "JDK: $jdk" -ForegroundColor Cyan

# ---------------------------------------------------------------- 2. MySQL
if (-not $env:DB_PASSWORD) {
    $segura = Read-Host 'Contrasena de MySQL para el usuario root' -AsSecureString
    $puntero = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
    try {
        $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($puntero)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($puntero)
    }
}

# Verifica que MySQL escuche en el puerto configurado (3307)
$puerto = 3307
$escucha = Get-NetTCPConnection -State Listen -LocalPort $puerto -ErrorAction SilentlyContinue
if (-not $escucha) {
    Write-Host "MySQL no esta escuchando en el puerto $puerto. Inicia el servicio MySQL80 e intenta de nuevo." -ForegroundColor Red
    exit 1
}

# ---------------------------------------------------------------- 3. API
$puertoApi = 8080
if (Get-NetTCPConnection -State Listen -LocalPort $puertoApi -ErrorAction SilentlyContinue) {
    Write-Host "Ya hay un proceso escuchando en el puerto $puertoApi (la API puede estar corriendo)." -ForegroundColor Yellow
    Write-Host "Swagger UI: http://localhost:$puertoApi/swagger-ui.html" -ForegroundColor Green
    exit 0
}

Write-Host 'Compilando el proyecto...' -ForegroundColor Cyan
& .\mvnw.cmd -B -q -DskipTests package
if ($LASTEXITCODE -ne 0) { Write-Host 'La compilacion fallo.' -ForegroundColor Red; exit 1 }

Write-Host "Levantando la API en http://localhost:$puertoApi ..." -ForegroundColor Cyan
Start-Process -FilePath (Join-Path $env:JAVA_HOME 'bin\java.exe') `
    -ArgumentList '-jar', 'target\biblioteca-api-1.0.0.jar' `
    -WorkingDirectory $PSScriptRoot | Out-Null

$intentos = 0
while ($intentos -lt 40) {
    Start-Sleep -Seconds 2
    if (Get-NetTCPConnection -State Listen -LocalPort $puertoApi -ErrorAction SilentlyContinue) { break }
    $intentos++
}

if (Get-NetTCPConnection -State Listen -LocalPort $puertoApi -ErrorAction SilentlyContinue) {
    Write-Host ''
    Write-Host 'API en linea:' -ForegroundColor Green
    Write-Host "  Swagger UI : http://localhost:$puertoApi/swagger-ui.html"
    Write-Host "  OpenAPI    : http://localhost:$puertoApi/v3/api-docs"
    Write-Host "  Login      : POST http://localhost:$puertoApi/api/auth/login"
}
else {
    Write-Host 'La API no respondio en 80 segundos. Revisa la consola de Java para ver el error.' -ForegroundColor Red
    exit 1
}
