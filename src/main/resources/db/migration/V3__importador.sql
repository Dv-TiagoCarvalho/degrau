-- Importador automático de vagas: fontes (páginas de carreira no Greenhouse/Lever) e fila de revisão.

CREATE TABLE fontes_vagas (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    empresa_nome     VARCHAR(120) NOT NULL,
    tipo             VARCHAR(20)  NOT NULL,
    identificador    VARCHAR(120) NOT NULL,
    somente_brasil   BOOLEAN      NOT NULL DEFAULT TRUE,
    ativa            BOOLEAN      NOT NULL DEFAULT TRUE,
    ultima_execucao  DATETIME(6),
    ultimo_resultado VARCHAR(300),
    criada_em        DATETIME(6)  NOT NULL,
    CONSTRAINT uk_fontes_tipo_identificador UNIQUE (tipo, identificador)
);

CREATE TABLE vagas_importadas (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    fonte_id      BIGINT       NOT NULL,
    externo_id    VARCHAR(120) NOT NULL,
    titulo        VARCHAR(140) NOT NULL,
    local_texto   VARCHAR(200),
    descricao     TEXT         NOT NULL,
    link          VARCHAR(500) NOT NULL,
    area          VARCHAR(30)  NOT NULL,
    nivel         VARCHAR(20)  NOT NULL,
    modelo        VARCHAR(20)  NOT NULL,
    contrato      VARCHAR(20)  NOT NULL,
    cidade        VARCHAR(80),
    estado        VARCHAR(2),
    tecnologias   VARCHAR(300),
    status        VARCHAR(20)  NOT NULL,
    vaga_id       BIGINT,
    vista_em      DATETIME(6)  NOT NULL,
    criada_em     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_importadas_fonte_externo UNIQUE (fonte_id, externo_id),
    CONSTRAINT fk_importadas_fonte FOREIGN KEY (fonte_id) REFERENCES fontes_vagas (id) ON DELETE CASCADE,
    CONSTRAINT fk_importadas_vaga FOREIGN KEY (vaga_id) REFERENCES vagas (id) ON DELETE SET NULL
);

CREATE INDEX idx_importadas_status ON vagas_importadas (status);
