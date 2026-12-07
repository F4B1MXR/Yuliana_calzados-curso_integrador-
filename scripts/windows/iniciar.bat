@echo off
REM ==========================================================
REM  Yuliana Calzados - Compilar con Maven y ejecutar la aplicacion
REM  1) mvnw clean package  -> genera target\avance_n2-0.0.1-SNAPSHOT.jar (corre las pruebas)
REM  2) java -jar           -> inicia la app en http://localhost:8080
REM ==========================================================
setlocal
cd /d "%~dp0\..\.."
call mvnw.cmd -B clean package
if errorlevel 1 (
    echo [ERROR] Fallo la compilacion o alguna prueba. Revisa el mensaje de arriba.
    exit /b 1
)
java -jar target\avance_n2-0.0.1-SNAPSHOT.jar
endlocal
