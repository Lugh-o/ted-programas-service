CREATE TABLE auditoria_pendente (
    id UUID PRIMARY KEY,
    ocorrido_em TIMESTAMP WITH TIME ZONE NOT NULL,
    usuario_id BIGINT,
    usuario_email VARCHAR(254),
    usuario_nome VARCHAR(150),
    tipo VARCHAR(30) NOT NULL,
    metodo VARCHAR(10) NOT NULL,
    rota VARCHAR(500) NOT NULL,
    recurso_id VARCHAR(50),
    status_http INTEGER NOT NULL,
    correlacao_id VARCHAR(64),
    tentativas INTEGER NOT NULL DEFAULT 0,
    proxima_tentativa TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    entregue_em TIMESTAMP WITH TIME ZONE
);

CREATE INDEX ix_auditoria_pendente_envio ON auditoria_pendente(proxima_tentativa)
    WHERE entregue_em IS NULL;
