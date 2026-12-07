#!/bin/sh
# ==========================================================
#  Yuliana Calzados - Verifica la salud de la app (para cron o monitoreo)
#  Uso: ./scripts/linux/verificar-salud.sh [url]
#  Si la app no responde, lo anota en logs/salud-script.txt y sale con error.
# ==========================================================
URL="${1:-http://localhost:8080}"
cd "$(dirname "$0")/../.."; mkdir -p logs
if RESPUESTA=$(curl -s -f --max-time 10 "$URL/actuator/health") && echo "$RESPUESTA" | grep -q '"UP"'; then
    echo "$(date '+%F %T') OK $URL" >> logs/salud-script.txt
    echo "[OK] $RESPUESTA"
else
    echo "$(date '+%F %T') ALERTA la app no responde en $URL" >> logs/salud-script.txt
    echo "[ALERTA] La aplicación no responde en $URL" >&2
    exit 1
fi
