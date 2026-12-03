# Degrau

**Plataforma de vagas para quem está começando a carreira: estágio, trainee, júnior e jovem aprendiz.**

🌐 **No ar:** [degrau.dev.br](https://degrau.dev.br)

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![Mercado Pago](https://img.shields.io/badge/Pagamentos-Mercado%20Pago-00B1EA)

Projeto pessoal que desenvolvi do zero e coloquei em produção: back-end, front-end, banco de dados, pagamentos, deploy em servidor próprio e SEO.

---

## O que a plataforma faz

**Para candidatos**
- Busca com filtros por área, nível, modelo de trabalho, estado e cidade, que entende sinônimos ("ti", "dev", "jr", "intern").
- Perfil com currículo em PDF, candidatura em um clique e acompanhamento das etapas com aviso por e-mail.

**Para empresas**
- Publicação de vagas grátis, painel de candidatos e etapas de seleção.
- **Destaque pago** da vaga por Pix ou cartão, integrado ao Mercado Pago.

**Para o administrador**
- **Importador automático**: consulta todo dia as APIs públicas de vagas do Greenhouse e da Lever, filtra só vagas de início de carreira no Brasil e classifica por área e nível.
- **Adicionar vaga pelo link**: lê a página da vaga (JSON-LD ou meta tags) e preenche o formulário sozinho.
- **Conferência diária de links**: tira do ar as vagas cujo link original foi encerrado.
- Painel com visitas, origem do tráfego e cliques por vaga, além de moderação e relatório de receita.

---

## Destaques técnicos

| Tema | O que foi feito |
|---|---|
| **API e segurança** | API REST com Spring Security e JWT, regras de acesso por perfil, limite de tentativas de login e Bean Validation |
| **Banco de dados** | MySQL 8 com migrações versionadas (Flyway) e H2 no desenvolvimento |
| **Pagamentos** | API de Orders do Mercado Pago, webhook que reconsulta a order na API antes de liberar e chave de idempotência por pagamento |
| **Integrações** | Clientes HTTP para Greenhouse e Lever e leitor de links protegido contra SSRF (só IPs públicos, limite de redirecionamentos e de tamanho) |
| **SEO** | Páginas renderizadas no servidor, dados estruturados `JobPosting` (Google Vagas), sitemap, canonical, Open Graph e landing pages geradas por busca, como `/vagas/estagio/ti/belo-horizonte-mg` |
| **Tarefas agendadas** | Importação, renovação de validade e conferência de links com `@Scheduled` |
| **LGPD** | Exportação dos dados e exclusão de conta pelo próprio usuário |
| **Deploy** | VPS Linux com Docker Compose (app + MySQL + Caddy com HTTPS automático) e script de atualização com rsync |
| **Testes** | Teste de integração que cobre o fluxo completo: cadastro, vaga, busca, candidatura, etapas, permissões, pagamento simulado, SEO e LGPD |

---

## Arquitetura

```
Navegador ──HTTPS──▶ Caddy ──▶ Spring Boot (Java 21) ──▶ MySQL 8
                                   │
                                   ├─▶ Mercado Pago (pagamentos + webhook)
                                   ├─▶ Greenhouse / Lever (importação diária)
                                   └─▶ SMTP (e-mails)
```

Organização por domínio:

```
src/main/java/br/com/degrau
├── auth/          cadastro, login, redefinição de senha
├── candidato/     perfil e currículo
├── candidatura/   candidaturas e etapas
├── empresa/       perfil da empresa
├── vaga/          vagas, busca com filtros e sinônimos, destaque
├── pagamento/     Mercado Pago (checkout, webhook, simulação)
├── importador/    importação automática (Greenhouse e Lever)
├── curadoria/     leitura de vaga por link e conferência de links
├── estatistica/   visitas, origens e cliques
├── site/          páginas com SEO, landing pages, sitemap, robots
├── seguranca/     JWT, filtros e regras de acesso
├── admin/         painel administrativo
├── conta/         senha e LGPD
└── email/         e-mails assíncronos
```

O front-end é HTML, CSS e JavaScript puro (módulos ES), servido pelo próprio Spring Boot.

---

## Rodando localmente

Requisitos: **Java 21** e **Maven**.

```bash
git clone https://github.com/Dv-TiagoCarvalho/degrau.git
cd degrau
mvn spring-boot:run
```

Abra http://localhost:8080. No modo de desenvolvimento o projeto usa um banco H2 e cria vagas de exemplo e contas de teste (senha `demo12345`):

| Perfil | E-mail |
|---|---|
| Candidato | candidato@demo.com |
| Empresa | empresa@demo.com |
| Admin | admin@demo.com |

Sem token do Mercado Pago, o pagamento roda em **modo simulação**. Os testes rodam com `mvn test`.

Com Docker (produção):

```bash
bash scripts/gerar-env.sh      # cria o .env com senhas aleatórias
docker compose up -d --build
```

Guia completo de configuração e deploy: [docs/GUIA-COMPLETO.md](docs/GUIA-COMPLETO.md)

---

## Autor

**Tiago Carvalho**, estudante de Ciência da Computação (UniBH) e desenvolvedor back-end Java.

[LinkedIn](https://www.linkedin.com/in/tiago-carvalho-31065a368) · [GitHub](https://github.com/Dv-TiagoCarvalho) · tiagocarvalho0606@gmail.com
