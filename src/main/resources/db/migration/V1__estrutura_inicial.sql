-- Estrutura inicial da plataforma Degrau.
-- Compatível com MySQL 8 (produção) e H2 em modo MySQL (desenvolvimento e testes).

CREATE TABLE usuarios (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome              VARCHAR(120) NOT NULL,
    email             VARCHAR(160) NOT NULL,
    senha_hash        VARCHAR(100) NOT NULL,
    papel             VARCHAR(20)  NOT NULL,
    ativo             BOOLEAN      NOT NULL DEFAULT TRUE,
    termos_aceitos_em DATETIME(6),
    criado_em         DATETIME(6)  NOT NULL,
    ultimo_acesso_em  DATETIME(6),
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

CREATE TABLE tokens_senha (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT      NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expira_em  DATETIME(6) NOT NULL,
    usado_em   DATETIME(6),
    CONSTRAINT fk_tokens_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
CREATE INDEX idx_tokens_hash ON tokens_senha (token_hash);

CREATE TABLE candidatos (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id    BIGINT       NOT NULL,
    telefone      VARCHAR(30),
    cidade        VARCHAR(80),
    estado        VARCHAR(2),
    titulo        VARCHAR(120),
    sobre         TEXT,
    area          VARCHAR(30),
    nivel         VARCHAR(20),
    formacao      VARCHAR(160),
    linkedin      VARCHAR(200),
    github        VARCHAR(200),
    portfolio     VARCHAR(200),
    habilidades   VARCHAR(300),
    atualizado_em DATETIME(6)  NOT NULL,
    CONSTRAINT uk_candidatos_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_candidatos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE TABLE curriculos (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidato_id  BIGINT       NOT NULL,
    nome_arquivo  VARCHAR(200) NOT NULL,
    tipo_conteudo VARCHAR(100) NOT NULL,
    tamanho       INT          NOT NULL,
    conteudo      MEDIUMBLOB   NOT NULL,
    enviado_em    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_curriculos_candidato UNIQUE (candidato_id),
    CONSTRAINT fk_curriculos_candidato FOREIGN KEY (candidato_id) REFERENCES candidatos (id) ON DELETE CASCADE
);

CREATE TABLE empresas (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT       NOT NULL,
    nome       VARCHAR(120) NOT NULL,
    cnpj       VARCHAR(18),
    site       VARCHAR(200),
    descricao  TEXT,
    cidade     VARCHAR(80),
    estado     VARCHAR(2),
    tamanho    VARCHAR(30),
    segmento   VARCHAR(80),
    verificada BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_empresas_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_empresas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE TABLE vagas (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id    BIGINT,
    empresa_nome  VARCHAR(120)  NOT NULL,
    titulo        VARCHAR(140)  NOT NULL,
    descricao     TEXT          NOT NULL,
    requisitos    TEXT,
    beneficios    TEXT,
    area          VARCHAR(30)   NOT NULL,
    nivel         VARCHAR(20)   NOT NULL,
    modelo        VARCHAR(20)   NOT NULL,
    contrato      VARCHAR(20)   NOT NULL,
    cidade        VARCHAR(80),
    estado        VARCHAR(2),
    salario_min   DECIMAL(10, 2),
    salario_max   DECIMAL(10, 2),
    tecnologias   VARCHAR(300),
    link_externo  VARCHAR(500),
    status        VARCHAR(20)   NOT NULL,
    destaque_ate  DATETIME(6),
    visualizacoes INT           NOT NULL DEFAULT 0,
    cliques       INT           NOT NULL DEFAULT 0,
    criada_em     DATETIME(6)   NOT NULL,
    atualizada_em DATETIME(6)   NOT NULL,
    expira_em     DATETIME(6)   NOT NULL,
    CONSTRAINT fk_vagas_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE CASCADE
);
CREATE INDEX idx_vagas_publicas ON vagas (status, expira_em);
CREATE INDEX idx_vagas_area ON vagas (area);
CREATE INDEX idx_vagas_destaque ON vagas (destaque_ate);

CREATE TABLE candidaturas (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    vaga_id       BIGINT      NOT NULL,
    candidato_id  BIGINT      NOT NULL,
    mensagem      TEXT,
    status        VARCHAR(20) NOT NULL,
    criada_em     DATETIME(6) NOT NULL,
    atualizada_em DATETIME(6) NOT NULL,
    CONSTRAINT uk_candidaturas_vaga_candidato UNIQUE (vaga_id, candidato_id),
    CONSTRAINT fk_candidaturas_vaga FOREIGN KEY (vaga_id) REFERENCES vagas (id) ON DELETE CASCADE,
    CONSTRAINT fk_candidaturas_candidato FOREIGN KEY (candidato_id) REFERENCES candidatos (id) ON DELETE CASCADE
);

CREATE TABLE pagamentos (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_id             BIGINT         NOT NULL,
    vaga_id                BIGINT         NOT NULL,
    plano                  VARCHAR(30)    NOT NULL,
    dias                   INT            NOT NULL,
    valor                  DECIMAL(10, 2) NOT NULL,
    status                 VARCHAR(20)    NOT NULL,
    gateway_preferencia_id VARCHAR(100),
    gateway_pagamento_id   VARCHAR(100),
    criado_em              DATETIME(6)    NOT NULL,
    pago_em                DATETIME(6),
    CONSTRAINT fk_pagamentos_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE CASCADE,
    CONSTRAINT fk_pagamentos_vaga FOREIGN KEY (vaga_id) REFERENCES vagas (id) ON DELETE CASCADE
);
CREATE INDEX idx_pagamentos_status ON pagamentos (status);
