@echo off
REM ==========================================================
REM  Yuliana Calzados - Programa el respaldo diario (cron job de Windows)
REM  Crea una tarea en el Programador de tareas que ejecuta
REM  respaldar.bat todos los dias a las 2:00 a. m.
REM  Ejecutar UNA vez como administrador.
REM  Antes: define DB_PASSWORD como variable de entorno del usuario
REM  (setx DB_PASSWORD "tu_clave") para que no pregunte la clave.
REM ==========================================================
schtasks /create /tn "YulianaCalzados\RespaldoDiario" /tr "\"%~dp0respaldar.bat\"" /sc daily /st 02:00 /f
if errorlevel 1 (
    echo [ERROR] No se pudo crear la tarea. Ejecuta este archivo como administrador.
    exit /b 1
)
echo [OK] Tarea creada. Para verla: schtasks /query /tn "YulianaCalzados\RespaldoDiario"
echo Para borrarla: schtasks /delete /tn "YulianaCalzados\RespaldoDiario" /f
