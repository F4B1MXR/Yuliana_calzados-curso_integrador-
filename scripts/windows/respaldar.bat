@echo off
REM ==========================================================
REM  Yuliana Calzados - Respaldo de la base de datos (mysqldump)
REM  Uso: doble clic, o programarlo con programar-respaldo.bat
REM  Guarda el archivo en la carpeta backups\ y borra los de
REM  mas de 7 dias.
REM  La contrasena NO se guarda aqui: se lee de DB_PASSWORD o
REM  se pregunta al ejecutar.
REM ==========================================================
setlocal
cd /d "%~dp0\..\.."

if "%MYSQL_BIN%"=="" set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.4\bin"
if "%DB_NAME%"=="" set "DB_NAME=yuliana_calzados3"
if "%DB_USERNAME%"=="" set "DB_USERNAME=root"
if "%DIAS%"=="" set "DIAS=7"

if not exist backups mkdir backups

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm"') do set FECHA=%%i
set "ARCHIVO=backups\%DB_NAME%_%FECHA%.sql"

echo Creando respaldo de %DB_NAME% en %ARCHIVO% ...
if "%DB_PASSWORD%"=="" (
    "%MYSQL_BIN%\mysqldump.exe" -u %DB_USERNAME% -p --single-transaction --routines --triggers --default-character-set=utf8mb4 %DB_NAME% > "%ARCHIVO%"
) else (
    set "MYSQL_PWD=%DB_PASSWORD%"
    "%MYSQL_BIN%\mysqldump.exe" -u %DB_USERNAME% --single-transaction --routines --triggers --default-character-set=utf8mb4 %DB_NAME% > "%ARCHIVO%"
)
if errorlevel 1 (
    echo [ERROR] No se pudo crear el respaldo.
    del "%ARCHIVO%" 2>nul
    echo %date% %time% ERROR respaldo %ARCHIVO% >> logs\respaldos-script.txt
    exit /b 1
)

echo Borrando respaldos con mas de %DIAS% dias...
forfiles /p backups /m %DB_NAME%_*.sql /d -%DIAS% /c "cmd /c del @path" 2>nul

if not exist logs mkdir logs
echo %date% %time% OK respaldo %ARCHIVO% >> logs\respaldos-script.txt
echo [OK] Respaldo creado: %ARCHIVO%
endlocal
