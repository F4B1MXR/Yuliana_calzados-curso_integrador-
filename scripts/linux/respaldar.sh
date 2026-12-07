#!/bin/sh
# ==========================================================
#  Yuliana Calzados - Respaldo de la base de datos (servidor Linux)
#  Uso: ./scripts/linux/respaldar.sh
#  Variables: DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD, DIAS
#  Cron (todos los días a las 2:00): ver scripts/linux/crontab.txt
# ==========================================================
set -eu
cd "$(dirname "$0")/../.."

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-yuliana_calzados3}"
DB_USERNAME="${DB_USERNAME:-root}"
DIAS="${DIAS:-7}"

mkdir -p backups logs
ARCHIVO="backups/${DB_NAME}_$(date +%Y-%m-%d_%H-%M).sql.gz"

TEMP="$ARCHIVO.tmp"
if MYSQL_PWD="${DB_PASSWORD:-}" mysqldump -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USERNAME" \
        --single-transaction --routines --triggers --default-character-set=utf8mb4 \
        "$DB_NAME" > "$TEMP"; then
    gzip -c "$TEMP" > "$ARCHIVO" && rm -f "$TEMP"
    find backups -name "${DB_NAME}_*.sql.gz" -mtime +"$DIAS" -delete
    echo "$(date '+%F %T') OK respaldo $ARCHIVO" >> logs/respaldos-script.txt
    echo "[OK] Respaldo creado: $ARCHIVO"
else
    rm -f "$TEMP" "$ARCHIVO"
    echo "$(date '+%F %T') ERROR respaldo $ARCHIVO" >> logs/respaldos-script.txt
    echo "[ERROR] No se pudo crear el respaldo" >&2
    exit 1
fi
