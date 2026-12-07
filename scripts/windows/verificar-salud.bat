@echo off
REM ==========================================================
REM  Yuliana Calzados - Verifica que la app este funcionando
REM  Consulta /actuator/health. Uso: verificar-salud.bat [url]
REM ==========================================================
setlocal
set "URL=%~1"
if "%URL%"=="" set "URL=http://localhost:8080"
curl -s -f "%URL%/actuator/health"
if errorlevel 1 (
    echo.
    echo [ALERTA] La aplicacion NO responde en %URL%
    exit /b 1
)
echo.
echo [OK] La aplicacion responde.
endlocal
