#!/bin/sh
# ==========================================================
#  Yuliana Calzados - Despliegue con Docker (usa el Dockerfile del proyecto)
#  1) Construye la imagen (Maven compila y corre las pruebas dentro)
#  2) Reemplaza el contenedor anterior y lo inicia en el puerto 8080
#  Variables necesarias: DB_URL, DB_USERNAME, DB_PASSWORD (y MP_ACCESS_TOKEN)
# ==========================================================
set -eu
cd "$(dirname "$0")/../.."
docker build -t yuliana-calzados:latest .
docker rm -f yuliana-calzados 2>/dev/null || true
docker run -d --name yuliana-calzados --restart unless-stopped -p 8080:10000 \
    -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e MP_ACCESS_TOKEN \
    -v "$(pwd)/backups:/app/backups" -v "$(pwd)/logs:/app/logs" -v "$(pwd)/uploads:/app/uploads" \
    yuliana-calzados:latest
sleep 20
./scripts/linux/verificar-salud.sh http://localhost:8080
