-- Contador de visitas próprio: só totais por dia, sem IP, sem cookie e sem identificar ninguém.
CREATE TABLE estatisticas (
    dia   DATE         NOT NULL,
    tipo  VARCHAR(20)  NOT NULL,
    chave VARCHAR(160) NOT NULL,
    total INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (dia, tipo, chave)
);
