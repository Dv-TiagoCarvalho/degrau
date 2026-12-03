#!/usr/bin/env bash
# Backup do banco (vagas, empresas, candidatos e currículos). Guarda os últimos 14 dias em ./backups.
#   bash scripts/backup.sh
# Para rodar todo dia às 3h:  crontab -e  e adicione a linha:
#   0 3 * * * cd $HOME/degrau && bash scripts/backup.sh >> backups/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")/.."
set -a; . ./.env; set +a
mkdir -p backups
chmod 700 backups
ARQUIVO="backups/degrau-$(date +%Y-%m-%d_%H%M).sql.gz"
docker compose exec -T -e MYSQL_PWD="$DB_SENHA_ROOT" mysql \
  mysqldump -u root --single-transaction --routines --no-tablespaces degrau | gzip > "$ARQUIVO"
chmod 600 "$ARQUIVO"
find backups -name 'degrau-*.sql.gz' -mtime +14 -delete
echo "$(date '+%F %T') backup ok: $ARQUIVO ($(du -h "$ARQUIVO" | cut -f1))"
