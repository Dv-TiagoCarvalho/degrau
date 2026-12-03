# Colocar o Degrau no ar (Azure for Students)

Custo: o domínio `.com.br` (R$ 40/ano no Registro.br). A máquina usa as horas grátis de 12 meses do Azure for Students; o IP fixo e o disco saem dos US$ 100 de crédito.

O que fica no ar: **Caddy** (HTTPS automático) → **Degrau** (Java) → **MySQL**, tudo com Docker numa máquina só. Só as portas 80 e 443 ficam abertas para a internet.

---

## 1. Domínio

1. Registre o domínio em https://registro.br (ex.: `degrau.com.br`).
2. Deixe a tela de DNS aberta: no passo 3 você vai apontar o domínio para o servidor.

## 2. Servidor na Azure

1. Ative o **Azure for Students** com o e-mail da faculdade: https://azure.microsoft.com/free/students
2. No portal, crie um **alerta de gasto**: *Cost Management → Budgets → Add*, valor US$ 10, com aviso por e-mail.
3. *Virtual machines → Create → Azure virtual machine*:
   - **Image:** Ubuntu Server 24.04 LTS
   - **Size:** `B1s` (ou `B2ats_v2`, que também tem horas grátis e 2 processadores)
   - **Region:** Brazil South (se o tamanho não aparecer, use East US)
   - **Authentication:** SSH public key → *Generate new key pair*. Baixe o arquivo `.pem` e guarde bem: é a chave do servidor.
   - **Username:** `azureuser`
   - **Inbound ports:** SSH (22), HTTP (80), HTTPS (443)
4. Depois de criada, abra a máquina → *Networking* (ou o recurso de IP público) e deixe o **IP como Static**. Anote o IP.
5. Recomendado: em *Networking*, edite a regra da porta 22 e troque *Source* para **My IP**, para só o seu computador conseguir entrar.

## 3. Apontar o domínio

No Registro.br, em *DNS → Editar zona* (modo avançado), crie dois registros **A** com o IP do servidor:

| Nome | Tipo | Valor |
|---|---|---|
| (vazio / @) | A | IP do servidor |
| www | A | IP do servidor |

A propagação pode levar de minutos a algumas horas.

## 4. Mandar o projeto e preparar o servidor

No Terminal do Mac, um comando por vez (troque `IP` e o caminho da chave):

```bash
chmod 400 ~/Downloads/degrau-chave.pem
scp -i ~/Downloads/degrau-chave.pem ~/Downloads/degrau.zip azureuser@IP:~
ssh -i ~/Downloads/degrau-chave.pem azureuser@IP
```

Já dentro do servidor:

```bash
sudo apt-get update && sudo apt-get install -y unzip
unzip degrau.zip
cd degrau
sudo bash scripts/preparar-servidor.sh
exit
```

O script liga atualizações automáticas de segurança, firewall (só 22/80/443), 2 GB de swap, Docker e proteção do SSH.

## 5. Configurar e subir

Entre de novo (`ssh -i ... azureuser@IP`) e:

```bash
cd degrau
bash scripts/gerar-env.sh
docker compose up -d --build
```

- O `gerar-env.sh` pergunta o domínio, seu e-mail e o token de produção do Mercado Pago (pode deixar em branco e colocar depois). Ele gera senhas aleatórias e **mostra a senha do admin uma vez só**. Guarde num gerenciador de senhas.
- A primeira subida compila o projeto e leva uns 10 minutos numa máquina pequena.
- Acompanhe com `docker compose logs -f app` (Ctrl+C sai). Quando aparecer `Started DegrauApplication`, abra `https://seudominio`.

Na primeira subida, as empresas de `app.importador.fontes-iniciais` (application.yml) são cadastradas sozinhas e a primeira busca roda em segundo plano. Entre como admin → **Importador** e revise a fila.

## 6. Mercado Pago em produção

1. Na sua aplicação do Mercado Pago, aba **Produção** → ative as credenciais e copie o **Access Token de produção**.
2. No servidor: `nano .env`, coloque o token em `MERCADO_PAGO_ACCESS_TOKEN=`, salve (Ctrl+O, Enter, Ctrl+X) e rode `docker compose up -d`.
3. Em **Configuração de webhooks → Produção**: URL `https://seudominio/api/pagamentos/webhook`, evento **Order (Mercado Pago)**, salvar.

## 7. Backup diário

```bash
bash scripts/backup.sh
crontab -e
```

No editor, adicione a linha abaixo, salve e saia:

```
0 3 * * * cd $HOME/degrau && bash scripts/backup.sh >> backups/backup.log 2>&1
```

O backup fica no próprio servidor (últimos 14 dias). De vez em quando, baixe uma cópia para o seu computador:

```bash
scp -i ~/Downloads/degrau-chave.pem "azureuser@IP:degrau/backups/*.sql.gz" ~/Downloads/
```

## 8. Atualizar o site depois

Mande o zip novo, troque os arquivos e suba de novo. O `.env` e o banco ficam intactos:

```bash
scp -i ~/Downloads/degrau-chave.pem ~/Downloads/degrau.zip azureuser@IP:~
ssh -i ~/Downloads/degrau-chave.pem azureuser@IP
cd ~ && unzip -o degrau.zip && cd degrau && docker compose up -d --build
```

## Checklist de segurança

- [ ] Senhas do `.env` geradas pelo `gerar-env.sh` (nunca digitadas à mão) e `.env` fora do GitHub
- [ ] Porta 22 liberada só para o seu IP; login só com chave
- [ ] Só 80 e 443 abertas (a aplicação e o MySQL não aparecem para a internet)
- [ ] HTTPS funcionando (cadeado no navegador) e `http://` redirecionando para `https://`
- [ ] Backup diário configurado e testado
- [ ] Alerta de gasto na Azure
- [ ] Mercado Pago com token de produção e webhook configurado
- [ ] Google Search Console com o sitemap `https://seudominio/sitemap.xml`
