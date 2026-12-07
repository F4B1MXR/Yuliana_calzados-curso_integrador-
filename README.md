# Yuliana Calzados

## Descripción del proyecto

Yuliana Calzados es un sistema web orientado a la venta de calzado femenino. Su objetivo es facilitar la gestión comercial y el proceso de compra mediante una aplicación web.

## Tecnologías utilizadas

- Java
- Spring Boot
- Spring MVC y Thymeleaf
- Spring Data JPA / Hibernate
- MySQL
- Maven
- HTML, CSS y JavaScript
- Bootstrap

## Funcionalidades

- Visualización de productos de calzado.
- Carrito de compras.
- Proceso de compra.
- Registro de ventas.
- Actualización del stock de productos.
- Gestión de productos y otras funcionalidades según los módulos implementados.

## Requisitos previos

- JDK compatible con el proyecto.
- MySQL Server.
- Git.
- Visual Studio Code u otro IDE compatible con Java.

## Instalación y ejecución

1. Clonar el repositorio desde GitHub.
2. Crear la base de datos `yuliana_calzados3` en MySQL y ejecutar `schema_yuliana_calzados.sql` y `datos.sql`.
3. Copiar `application-local.properties.example` a `src/main/resources/application-local.properties` y poner la contraseña de tu MySQL. Ese archivo no se sube a GitHub (está en `.gitignore`); en Render se usan las variables de entorno.
4. Abrir una terminal en la carpeta del proyecto.
5. Ejecutar la aplicación en Windows:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

6. Abrir el navegador y acceder a `http://localhost:8080/`.

## Pruebas

```powershell
.\mvnw.cmd test      # 106 pruebas automáticas (JUnit 5 + Mockito + MockMvc, base H2 en memoria)
.\mvnw.cmd verify    # además genera el reporte de cobertura en target/site/jacoco/index.html
```

## Documentación técnica (Javadoc)

```powershell
.\mvnw.cmd javadoc:javadoc
```

Se genera en `target/reports/apidocs/index.html`. Cada paquete describe su capa (MVC + DAO).

## Monitoreo

- **Salud:** `http://localhost:8080/actuator/health` (público). Con sesión de administrador muestra el detalle: base de datos, disco y respaldos.
- **Rendimiento y métricas:** `/actuator/metrics` y `/actuator/prometheus` (solo administrador). Incluye tiempos de respuesta, memoria, CPU y métricas del negocio (`yuliana.*`).
- **Panel Monitoreo:** menú del administrador → *Monitoreo*. Resume salud, rendimiento, métricas, tareas automáticas y últimos eventos.
- **Logs** (`src/main/resources/logback-spring.xml`), con niveles ERROR/WARN/INFO/DEBUG, rotación diaria e historial de 30 a 90 días:
  - `logs/yuliana-calzados.txt`: log general.
  - `logs/seguridad.txt`: logins, bloqueos, accesos denegados, respaldos.
  - `logs/rendimiento.txt`: peticiones lentas (más de 1500 ms) y errores 5xx.
  - `logs/mantenimiento.txt`: resultado de las tareas automáticas.

## Mantenimiento

**Tareas automáticas (cron jobs dentro de la app, `TareasProgramadas`):**

| Tarea | Horario (configurable en `application.properties`) |
|---|---|
| Respaldo de la base de datos + borrar respaldos de más de 7 días | Todos los días, 2:00 a. m. |
| Sincronizar pagos pendientes con Mercado Pago | Cada 30 minutos |
| Reporte diario (pedidos pendientes, stock bajo) en el log | Todos los días, 8:00 a. m. |

**Respaldos desde el panel:** menú del administrador → *Respaldos* (crear, descargar, restaurar, eliminar).

**Scripts** (carpeta `scripts/`):

| Windows | Linux / servidor | Qué hace |
|---|---|---|
| `windows\respaldar.bat` | `linux/respaldar.sh` | Respaldo con `mysqldump` en `backups/` y borra los de más de 7 días |
| `windows\restaurar.bat archivo.sql` | `linux/restaurar.sh archivo.sql.gz` | Restaura un respaldo (pide confirmación) |
| `windows\programar-respaldo.bat` | `linux/crontab.txt` | Programa el respaldo diario (Programador de tareas / cron) |
| `windows\verificar-salud.bat` | `linux/verificar-salud.sh` | Consulta `/actuator/health` y avisa si la app no responde |
| `windows\iniciar.bat` | `linux/desplegar.sh` | Compila con Maven y ejecuta / despliega con Docker |

La contraseña de MySQL nunca se escribe en los scripts: se toma de la variable `DB_PASSWORD` o se pregunta al ejecutarlos.

## Despliegue

- **Variables de entorno (obligatorias en Render):** `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `MP_ACCESS_TOKEN` y `APP_URL_PUBLICA`. En la PC, la base de datos se toma de `application-local.properties`.
- **Maven:** `.\mvnw.cmd clean package` genera `target/avance_n2-0.0.1-SNAPSHOT.jar` (corre las pruebas antes).
- **Docker:** el `Dockerfile` compila con Maven y ejecuta el `.jar` en Java 21 (puerto `PORT`, por defecto 10000). Ver `scripts/linux/desplegar.sh`.

## Control de versiones

El proyecto utiliza Git para registrar los cambios mediante commits y GitHub para alojar el repositorio remoto y mantener un historial de versiones.

## Estado del proyecto

Proyecto académico en desarrollo. La documentación y las funcionalidades se actualizarán conforme avance su implementación.