#!/usr/bin/env bash
# Cria o arquivo .env de produção com senhas aleatórias fortes.
#   bash scripts/gerar-env.sh
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -f .env ]; then
  echo "Já existe um .env. Para recriar, apague ou renomeie o atual primeiro."
  exit 1
fi

aleatorio() { openssl rand -base64 64 | tr -dc 'A-Za-z0-9' | head -c "$1"; }

read -rp "Domínio do site, sem https:// (ex.: degrau.com.br): " DOMINIO
read -rp "Seu e-mail de administrador: " ADMIN_EMAIL
read -rp "Access Token de PRODUÇÃO do Mercado Pago (Enter para deixar em branco): " MP_TOKEN

DOMINIO="${DOMINIO#https://}"; DOMINIO="${DOMINIO#http://}"; DOMINIO="${DOMINIO%/}"
ADMIN_SENHA="$(aleatorio 20)"

umask 077
cat > .env <<FIM
DOMINIO=${DOMINIO}
APP_URL=https://${DOMINIO}
DB_USUARIO=degrau
DB_SENHA=$(aleatorio 32)
DB_SENHA_ROOT=$(aleatorio 32)
JWT_SEGREDO=$(aleatorio 64)
ADMIN_EMAIL=${ADMIN_EMAIL}
ADMIN_SENHA=${ADMIN_SENHA}
MERCADO_PAGO_ACCESS_TOKEN=${MP_TOKEN}
GOOGLE_SITE_VERIFICATION=
IMPORTADOR_ATIVO=true
IMPORTADOR_PUBLICAR_AUTOMATICO=false
MAIL_HOST=
MAIL_PORT=587
MAIL_USUARIO=
MAIL_SENHA=
MAIL_REMETENTE=nao-responda@${DOMINIO}
FIM
chmod 600 .env

echo
echo "Arquivo .env criado (só o seu usuário consegue ler)."
echo "Login de administrador do site:"
echo "  e-mail: ${ADMIN_EMAIL}"
echo "  senha:  ${ADMIN_SENHA}"
echo "Guarde essa senha num gerenciador de senhas. Ela não aparece de novo."
