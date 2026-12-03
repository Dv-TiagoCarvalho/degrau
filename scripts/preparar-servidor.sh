#!/usr/bin/env bash
# Prepara um servidor Ubuntu 24.04 novo para rodar o Degrau. Rode uma vez, assim:
#   sudo bash scripts/preparar-servidor.sh
# Faz: atualizações automáticas de segurança, firewall (só SSH, 80 e 443), 2 GB de memória extra (swap),
# Docker + Docker Compose e proteção contra tentativas repetidas de login no SSH (fail2ban).
set -euo pipefail

if [ "$(id -u)" -ne 0 ]; then
  echo "Rode com sudo: sudo bash scripts/preparar-servidor.sh"
  exit 1
fi
USUARIO="${SUDO_USER:-$USER}"

echo "==> Atualizando o sistema"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get upgrade -y
apt-get install -y ca-certificates curl unzip ufw fail2ban unattended-upgrades docker.io docker-compose-v2

echo "==> Atualizações de segurança automáticas"
dpkg-reconfigure -f noninteractive unattended-upgrades

echo "==> Firewall: libera só SSH, HTTP e HTTPS"
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw allow 443/udp
ufw --force enable

echo "==> Memória extra (swap de 2 GB)"
if ! swapon --show | grep -q /swapfile; then
  fallocate -l 2G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  grep -q '/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi
sysctl -w vm.swappiness=10 >/dev/null
grep -q 'vm.swappiness' /etc/sysctl.conf || echo 'vm.swappiness=10' >> /etc/sysctl.conf

echo "==> SSH só com chave (sem senha)"
CHAVES="$(getent passwd "$USUARIO" | cut -d: -f6)/.ssh/authorized_keys"
if [ -d /etc/ssh/sshd_config.d ] && [ -s "$CHAVES" ]; then
  printf 'PasswordAuthentication no\nPermitRootLogin prohibit-password\n' > /etc/ssh/sshd_config.d/99-degrau.conf
  systemctl reload ssh || systemctl reload sshd || true
else
  echo "AVISO: nenhuma chave SSH encontrada em $CHAVES. Login por senha continua ligado."
  echo "       No seu computador rode: ssh-copy-id $USUARIO@<ip-do-servidor> e depois rode este script de novo."
fi

echo "==> Docker"
systemctl enable --now docker
usermod -aG docker "$USUARIO"
systemctl enable --now fail2ban

echo
echo "Pronto! Saia do servidor (exit) e entre de novo para o Docker funcionar sem sudo."
echo "Depois: cd degrau && bash scripts/gerar-env.sh && docker compose up -d --build"
