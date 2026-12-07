@echo off
REM ==========================================================
REM  Yuliana Calzados - Restaurar un respaldo
REM  Uso: restaurar.bat backups\yuliana_calzados3_2026-12-07_02-00.sql
REM  ATENCION: reemplaza los datos actuales por los del respaldo.
REM ==========================================================
setlocal
cd /d "%~dp0\..\.."
if "%~1"=="" (
    echo Uso: restaurar.bat ruta\del\respaldo.sql
    exit /b 1
)
if not exist "%~1" (
    echo [ERROR] No existe el archivo %~1
    exit /b 1
)
if "%MYSQL_BIN%"=="" set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.4\bin"
if "%DB_NAME%"=="" set "DB_NAME=yuliana_calzados3"
if "%DB_USERNAME%"=="" set "DB_USERNAME=root"

echo Se restaurara %~1 en la base %DB_NAME%. Los datos actuales se reemplazaran.
set /p CONFIRMA=Escribe SI para continuar: 
if /i not "%CONFIRMA%"=="SI" (
    echo Cancelado.
    exit /b 0
)
"%MYSQL_BIN%\mysql.exe" -u %DB_USERNAME% -p --default-character-set=utf8mb4 %DB_NAME% < "%~1"
if errorlevel 1 (
    echo [ERROR] No se pudo restaurar.
    exit /b 1
)
echo [OK] Respaldo restaurado.
endlocal
