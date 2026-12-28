$ErrorActionPreference = "Stop"

$RepoUrl = "https://github.com/sumpanha/SubmitCheckOSS.git"
$ZipUrl = "https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip"
$InstallDir = if ($env:SUBMITCHECK_HOME) { $env:SUBMITCHECK_HOME } else { Join-Path $env:USERPROFILE "SubmitCheck" }
$BinDir = Join-Path $InstallDir "bin"

Write-Host "==> Installing SubmitCheck into $InstallDir" -ForegroundColor Cyan

if ((Test-Path (Join-Path $InstallDir ".git")) -and (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host "==> Existing Git checkout found; pulling latest changes..."
    git -C $InstallDir pull --ff-only origin main
} elseif (Get-Command git -ErrorAction SilentlyContinue) {
    if (Test-Path $InstallDir) { Remove-Item -Recurse -Force $InstallDir }
    git clone --depth 1 $RepoUrl $InstallDir
} else {
    Write-Host "==> git not found; downloading MIT source archive..."
    $TmpZip = Join-Path $env:TEMP "submitcheck-main.zip"
    $TmpExtract = Join-Path $env:TEMP "submitcheck-extract"
    if (Test-Path $TmpExtract) { Remove-Item -Recurse -Force $TmpExtract }
    Invoke-WebRequest -Uri $ZipUrl -OutFile $TmpZip
    Expand-Archive -Path $TmpZip -DestinationPath $TmpExtract -Force
    if (Test-Path $InstallDir) { Remove-Item -Recurse -Force $InstallDir }
    Move-Item (Join-Path $TmpExtract "SubmitCheckOSS-main") $InstallDir
    Remove-Item -Force $TmpZip
    Remove-Item -Recurse -Force $TmpExtract
}

New-Item -ItemType Directory -Force -Path $BinDir | Out-Null

$LauncherPath = Join-Path $BinDir "submitcheck.cmd"
$LauncherContent = @"
@echo off
setlocal
set "SC_HOME=$InstallDir"
if "%1"=="start" (
  echo Starting SubmitCheck Backend in a new window and Frontend here...
  start "SubmitCheck Backend" cmd /k "cd /d "%SC_HOME%\backend" && mvn spring-boot:run -Dspring-boot.run.profiles=dev"
  cd /d "%SC_HOME%\frontend"
  if not exist node_modules call npm install
  call npm run dev
  exit /b 0
)
if "%1"=="docker" (
  cd /d "%SC_HOME%"
  docker compose --profile full up --build
  exit /b 0
)
if "%1"=="test" (
  cd /d "%SC_HOME%\backend" && call mvn test || exit /b 1
  cd /d "%SC_HOME%\frontend" && call npm install && call npm test && call npm run build
  exit /b %errorlevel%
)
if "%1"=="path" (
  echo %SC_HOME%
  exit /b 0
)
echo SubmitCheck CLI (MIT Licensed)
echo Usage:
echo   submitcheck start    Start backend (local H2 dev mode) + frontend at http://localhost:5173
echo   submitcheck docker   Start full Docker Compose stack at http://localhost:8081
echo   submitcheck test     Run backend and frontend test suites
echo   submitcheck path     Show local installation path
"@
Set-Content -Path $LauncherPath -Value $LauncherContent -Encoding ASCII

$CurrentUserPath = [Environment]::GetEnvironmentVariable("Path", "User")
if ($CurrentUserPath -notlike "*$BinDir*") {
    $NewPath = if ($CurrentUserPath) { "$CurrentUserPath;$BinDir" } else { $BinDir }
    [Environment]::SetEnvironmentVariable("Path", $NewPath, "User")
    $env:Path = "$env:Path;$BinDir"
}

Write-Host ""
Write-Host "SubmitCheck installed successfully!" -ForegroundColor Green
Write-Host "  Install directory : $InstallDir"
Write-Host "  Launcher command  : $LauncherPath"
Write-Host ""
Write-Host "Open a new PowerShell window and run:"
Write-Host "  submitcheck start    (No Docker - uses local dev DB)"
Write-Host "  submitcheck docker   (Docker Desktop full stack)"
