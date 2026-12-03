# Degrau — plataforma de vagas de estágio, trainee e júnior

Plataforma completa de vagas para quem está começando a carreira. A plataforma já aceita várias áreas e o lançamento é focado em Tecnologia.

**Para candidatos:** busca com filtros (área, nível, modelo, contrato, estado, cidade), perfil com currículo em PDF, candidatura em um clique e acompanhamento das etapas com aviso por e-mail.

**Para empresas:** publicação de vagas grátis e ilimitada, painel de candidatos com currículo, etapas de seleção, estatísticas de visualização e **destaque pago por Pix ou cartão (Mercado Pago)**.

**Para você (admin):** números da plataforma, moderação de vagas, vagas curadas (com link para a candidatura original), verificação de empresas e relatório de receita.

Também tem: SEO para o **Google Vagas** (veja a seção SEO abaixo), LGPD (exportar dados e excluir conta), redefinição de senha por e-mail, limite de tentativas de login e layout pensado para celular.

---

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Back-end | Java 21, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, Bean Validation |
| Banco | MySQL 8 em produção, H2 no desenvolvimento, migrações com Flyway |
| Front-end | HTML, CSS e JavaScript puro (módulos ES), servidos pelo próprio Spring Boot |
| Pagamentos | Mercado Pago Checkout Pro (Pix, cartão, boleto) com webhook |
| Deploy | Dockerfile e docker-compose prontos |

## Rodando no seu computador

Precisa de **Java 21** e **Maven** (no Mac: `brew install openjdk@21 maven`).

```bash
mvn spring-boot:run
```

Abra http://localhost:8080. No modo de desenvolvimento o banco é um H2 em arquivo (pasta `data/`) e o site já sobe com vagas de exemplo e estas contas (senha `demo12345` em todas):

| Tipo | E-mail |
|---|---|
| Candidato | candidato@demo.com |
| Empresa | empresa@demo.com |
| Admin | admin@demo.com |

Os e-mails (boas-vindas, nova candidatura, redefinição de senha) aparecem no console enquanto o SMTP não estiver configurado. Sem token do Mercado Pago, o destaque funciona em **modo simulação**, com um botão que aprova o pagamento sem cobrar.

Para recomeçar do zero, apague a pasta `data/`.

### Testes

```bash
mvn test
```

O teste de integração cobre o fluxo inteiro: cadastro da empresa, vaga publicada, busca, cadastro do candidato, envio de currículo, candidatura, mudança de etapa, permissões, destaque pago (simulado), página com SEO, sitemap, exportação e exclusão de conta.

## Estrutura

```
src/main/java/br/com/degrau
├── auth/          cadastro, login, redefinição de senha
├── candidato/     perfil e currículo (PDF guardado no banco)
├── candidatura/   candidaturas e etapas
├── empresa/       perfil da empresa
├── vaga/          vagas, busca com filtros, destaque
├── pagamento/     Mercado Pago (checkout, webhook, simulação)
├── admin/         painel administrativo
├── conta/         senha e LGPD (exportar / excluir)
├── site/          página da vaga com SEO, sitemap, robots, /api/config
├── seguranca/     JWT, filtro, regras de acesso, limite de tentativas
├── email/         e-mails assíncronos
└── config/        propriedades, dados iniciais, tarefas agendadas
src/main/resources
├── application.yml          configuração (perfis dev e prod)
├── db/migration/            scripts do banco (Flyway)
└── static/                  site (HTML, CSS, JS)
```

## SEO (Google e caixa de vagas do Google)

O que já está pronto:

- **Página de cada vaga montada no servidor**, em `/vaga/estagio-em-java-belo-horizonte-12`. O Google recebe a vaga completa em HTML, sem depender de JavaScript. Endereços antigos (`/vaga/12`, `/vaga.html?id=12`) levam um 301 para o novo, mantendo o `?utm_source=...`.
- **JobPosting** em cada vaga, seguindo as regras do Google: `identifier`, logo da empresa, `TELECOMMUTE` só para vaga 100% remota, salário com `MonetaryAmount` e `unitText: MONTH`, e `validThrough`. Sem `directApply`, porque a candidatura pede cadastro.
- **Ciclo de vida:** vaga pausada, encerrada ou vencida sai do Google (noindex, sem JobPosting) e mostra "Esta vaga foi encerrada". Depois de 45 dias, ou se for removida pela moderação, responde **410**. A validade padrão é de **30 dias** e a empresa pode renovar.
- **Um endereço por página:** `/`, `/vagas`, `/para-empresas`, `/termos` e `/privacidade`, com title, description, canonical e Open Graph. A imagem `img/og.png` aparece quando o link é compartilhado no LinkedIn e no WhatsApp. Os `.html` antigos levam 301.
- **Breadcrumb** visível e em JSON-LD na vaga. **Organization** e **WebSite** na home.
- **`sitemap.xml`** com `lastmod` real de cada vaga e **`robots.txt`**, que bloqueia as combinações de filtros da busca (`/vagas?`) e libera os dados que as páginas usam.

### Primeiros passos no Google (no dia em que o site entrar no ar)

1. Em search.google.com/search-console, adicione uma propriedade do tipo **Domínio** e crie o registro TXT no DNS. Outra opção é colocar o código em `GOOGLE_SITE_VERIFICATION`.
2. Envie `https://seudominio/sitemap.xml`.
3. Teste duas ou três vagas no **Teste de pesquisa aprimorada** (search.google.com/test/rich-results) e na Inspeção de URL.
4. Acompanhe toda semana os relatórios **Páginas** e **Vagas de emprego**.

### Próxima fase de SEO (quando houver vagas reais no banco)

- Páginas por tecnologia, nível e cidade (`/vagas/java/junior/belo-horizonte`) com mínimo de vagas para indexar.
- Página de cada empresa, páginas de salário com amostra e data, relatório mensal e guias (blog).
- Indexing API do Google. Peça a aprovação da cota cedo, porque a resposta demora.
- Botão "denunciar vaga", validação de CNPJ e bloqueio de vagas que cobram do candidato.

## Colocando na web

### Opção A — Railway (mais simples)

1. Suba o projeto para um repositório no GitHub (o `.gitignore` já deixa de fora `.env` e `data/`).
2. No Railway, crie um projeto **a partir do repositório** (ele detecta o `Dockerfile`).
3. Adicione um banco **MySQL** ao projeto.
4. No serviço da aplicação, configure as variáveis:

| Variável | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | `jdbc:mysql://HOST:PORTA/NOME_DO_BANCO?useSSL=true&serverTimezone=America/Sao_Paulo&characterEncoding=UTF-8` (dados do MySQL do Railway) |
| `DB_USUARIO` / `DB_SENHA` | usuário e senha do MySQL |
| `JWT_SEGREDO` | texto aleatório com 32+ caracteres (`openssl rand -base64 48`) |
| `APP_URL` | o endereço público, ex.: `https://degrau.com.br` |
| `ADMIN_EMAIL` / `ADMIN_SENHA` | sua conta de administrador |
| `GOOGLE_SITE_VERIFICATION` | (opcional) código da meta tag do Google Search Console |
| `MERCADO_PAGO_ACCESS_TOKEN` | token de produção (veja abaixo) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USUARIO`, `MAIL_SENHA`, `MAIL_REMETENTE` | SMTP do seu provedor de e-mail |

5. Gere um domínio no Railway ou aponte o seu (registre o `.com.br` no Registro.br).

### Opção B — Qualquer servidor com Docker (VPS)

```bash
bash scripts/gerar-env.sh   # cria o .env com senhas aleatórias
docker compose up -d --build
```

O `docker-compose.yml` já inclui o **Caddy**, que pega o certificado HTTPS sozinho para o domínio do `.env`. Só as portas 80 e 443 ficam abertas. Passo a passo completo para a Azure: **[DEPLOY-AZURE.md](DEPLOY-AZURE.md)**.

### Mercado Pago

A integração usa o **Checkout Pro via API de Orders** (`POST /v1/orders`).

1. Crie uma conta e acesse o painel de desenvolvedores do Mercado Pago (Integrações → Criar aplicação).
2. Escolha **Checkout Pro** e, em Tipo de API, **API de Orders**.
3. Copie o **Access Token** (primeiro o de teste, depois o de produção) para `MERCADO_PAGO_ACCESS_TOKEN`.
4. Em produção, abra a aplicação → **Webhooks** → modo Produção, informe `APP_URL/api/pagamentos/webhook`, marque o evento **Order (Mercado Pago)** e salve.
5. O destaque só é liberado depois que o servidor consulta a order direto na API do Mercado Pago e ela está `processed`. A página de retorno também confirma na hora, então o webhook é uma garantia extra (por exemplo, para Pix pago depois).

Testando em `localhost`: rode com o token de teste. Se o Mercado Pago recusar as URLs de retorno locais, a order é criada sem elas; depois de pagar, volte em Painel → Pagamentos → **Ver situação**.

Os preços dos planos ficam em `application.yml` (`app.pagamento.planos`).

### Importador automático de vagas

No painel **Admin → Importador**, cadastre a página de carreiras de empresas que usam **Greenhouse** (`boards.greenhouse.io/empresa`) ou **Lever** (`jobs.lever.co/empresa`). Pode colar o endereço inteiro.

- Todo dia às 6h (fuso de São Paulo) o Degrau consulta as APIs públicas de vagas desses sistemas, que foram feitas para sites de vagas e páginas de carreira.
- Entram só vagas de **estágio, aprendiz, trainee e júnior**. Com "só vagas no Brasil" marcado, entram só as que citam o Brasil, LATAM ou uma cidade brasileira conhecida. Desmarque para empresas brasileiras que listam só a cidade.
- As vagas novas vão para a **fila de revisão**: **Publicar** coloca no ar como vaga curada, com link para a candidatura original. **Ignorar** tira da fila.
- Vaga publicada que continua aberta na origem tem a validade renovada sozinha. Se some da página da empresa, sai do ar no Degrau.
- Variáveis: `IMPORTADOR_ATIVO` (padrão `true`) e `IMPORTADOR_PUBLICAR_AUTOMATICO` (padrão `false`; com `true`, as vagas completas entram no ar sem revisão).
- Gupy e LinkedIn não entram aqui: a Gupy não oferece API pública para terceiros e os termos do LinkedIn proíbem copiar vagas. Para essas, publique pela aba "Vaga curada" a partir da página de carreiras da própria empresa.

### E-mail

Qualquer SMTP funciona (Brevo, Amazon SES, Resend, Zoho, Gmail com senha de app). Para os e-mails não caírem no spam, configure SPF e DKIM do seu domínio no provedor escolhido.

## Antes de lançar (checklist)

- [ ] Revisar `termos.html` e `privacidade.html` com um advogado e preencher os campos entre colchetes (CNPJ/CPF, e-mail de contato, foro).
- [ ] Trocar `contato@degrau.com.br` no rodapé (`static/js/ui.js`) pelo seu e-mail.
- [ ] Confirmar se o nome **Degrau** e o domínio estão livres (Registro.br e INPI). Para trocar o nome, edite `APP_NOME`, os textos das páginas HTML e o logo.
- [ ] Gerar um `JWT_SEGREDO` forte e usar senhas fortes no banco e no admin.
- [ ] Fazer um pagamento real de teste com o token de produção.
- [ ] Ativar backups automáticos do MySQL.
- [ ] Cadastrar o site no Google Search Console e enviar o `sitemap.xml`.

## Como a plataforma ganha dinheiro

1. **Destaque de vaga** (já implementado): a empresa publica de graça e paga para a vaga aparecer no topo da busca e da página inicial.
2. **Próximos passos possíveis:** assinatura mensal para empresas que publicam muito, acesso ao banco de currículos, anúncios e afiliados de cursos para iniciantes.

Plano de lançamento sugerido para o nicho de TI estágio/júnior:

1. **Semana 1–2:** publicar de 30 a 50 vagas curadas (aba "Vaga curada" no admin) de empresas que já estão contratando, com o link da candidatura original. Assim o site nasce útil.
2. **Semana 2–4:** divulgar em grupos da faculdade, comunidades de programação e LinkedIn. Um post por dia com as melhores vagas, com link para o Degrau.
3. **Mês 2:** com candidatos chegando, oferecer para startups e consultorias publicarem de graça, mostrando as visualizações e cliques das vagas curadas delas.
4. **Mês 3 em diante:** vender o destaque para quem já publica e tem pressa para contratar.

## Próximas melhorias sugeridas

- Alertas de vagas por e-mail (o candidato salva uma busca e recebe as novas).
- Página pública de cada empresa com todas as vagas dela.
- Login com Google e LinkedIn.
- Recomendação de vagas por compatibilidade de habilidades (um bom projeto de IA para o portfólio).
- Armazenar currículos em um bucket (S3 ou Cloudflare R2) quando o volume crescer.
