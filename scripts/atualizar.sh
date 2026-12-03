#!/usr/bin/env bash
# Coloca a versão do seu computador no ar. Rode NO SEU MAC, dentro da pasta do projeto:
#   bash scripts/atualizar.sh
# Envia só o que mudou, reconstrói o app e reinicia (o site fica fora uns 20 a 40 segundos).
# O .env e os backups do servidor nunca são apagados nem substituídos.
set -euo pipefail
SERVIDOR="${SERVIDOR:-root@189.24.31.129}"
cd "$(dirname "$0")/.."

echo "==> Enviando arquivos para $SERVIDOR"
ssh "$SERVIDOR" 'command -v rsync >/dev/null || (apt-get update -qq && apt-get install -y -qq rsync >/dev/null)'
rsync -az --delete \
  --exclude '.env' --exclude 'backups/' --exclude 'target/' --exclude '.git/' --exclude '.idea/' \
  --exclude '.vscode/' --exclude '*.zip' --exclude '.DS_Store' --exclude 'uploads/' --exclude 'data/' \
  ./ "$SERVIDOR:degrau/"

echo "==> Reconstruindo e reiniciando o app (leva uns minutos)"
INICIO="$(ssh "$SERVIDOR" 'date -u +%Y-%m-%dT%H:%M:%SZ')"
ssh "$SERVIDOR" 'cd ~/degrau && docker compose build && docker compose up -d --force-recreate --no-deps app && docker compose up -d && docker image prune -f >/dev/null'

echo "==> Esperando o app iniciar"
for _ in $(seq 1 40); do
  if ssh "$SERVIDOR" 'cd ~/degrau && docker compose logs --since '"$INICIO"' app 2>/dev/null | grep -q "Started DegrauApplication"'; then
    echo "Pronto! Nova versão no ar."
    exit 0
  fi
  sleep 5
done
echo "O app não confirmou a subida em 3 minutos. Veja os erros com:"
echo "  ssh $SERVIDOR 'cd ~/degrau && docker compose logs --tail 60 app'"
exit 1
