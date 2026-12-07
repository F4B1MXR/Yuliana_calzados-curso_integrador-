#!/bin/sh
# ==========================================================
#  Yuliana Calzados - Restaurar un respaldo (servidor Linux)
#  Uso: ./scripts/linux/restaurar.sh backups/yuliana_calzados3_2026-12-07_02-00.sql.gz
# ==========================================================
set -eu
[ $# -eq 1 ] || { echo "Uso: $0 archivo.sql[.gz]"; exit 1; }
[ -f "$1" ] || { echo "[ERROR] No existe $1"; exit 1; }
DB_HOST="${DB_HOST:-localhost}"; DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-yuliana_calzados3}"; DB_USERNAME="${DB_USERNAME:-root}"

printf "Se reemplazarán los datos de %s. Escribe SI para continuar: " "$DB_NAME"
read -r CONFIRMA
[ "$CONFIRMA" = "SI" ] || { echo "Cancelado."; exit 0; }

case "$1" in
    *.gz) gunzip -c "$1" ;;
    *) cat "$1" ;;
esac | MYSQL_PWD="${DB_PASSWORD:-}" mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USERNAME" \
        --default-character-set=utf8mb4 "$DB_NAME"
echo "[OK] Respaldo restaurado."
