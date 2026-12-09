-- Automatizador: robôs, execuções e arquivos

CREATE TABLE robo (
    id                BIGSERIAL PRIMARY KEY,
    nome              VARCHAR(120) NOT NULL,
    descricao         VARCHAR(500) NOT NULL DEFAULT '',
    ativo             BOOLEAN      NOT NULL DEFAULT TRUE,
    fluxo             JSONB        NOT NULL,
    gatilho           VARCHAR(20)  NOT NULL DEFAULT 'MANUAL',
    agenda_cron       VARCHAR(60),
    proxima_execucao  TIMESTAMPTZ,
    webhook_token     VARCHAR(40)  NOT NULL UNIQUE,
    minutos_economizados_por_item INT NOT NULL DEFAULT 2,
    criado_em         TIMESTAMPTZ  NOT NULL,
    atualizado_em     TIMESTAMPTZ  NOT NULL
);

CREATE TABLE arquivo (
    id           BIGSERIAL PRIMARY KEY,
    nome         VARCHAR(200) NOT NULL,
    tipo         VARCHAR(100) NOT NULL,
    tamanho      BIGINT       NOT NULL,
    origem       VARCHAR(20)  NOT NULL,
    execucao_id  BIGINT,
    conteudo     BYTEA        NOT NULL,
    criado_em    TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_arquivo_nome ON arquivo (nome, criado_em DESC);

CREATE TABLE execucao (
    id                 BIGSERIAL PRIMARY KEY,
    robo_id            BIGINT       NOT NULL REFERENCES robo (id) ON DELETE CASCADE,
    status             VARCHAR(20)  NOT NULL,
    origem             VARCHAR(20)  NOT NULL,
    entrada            TEXT         NOT NULL DEFAULT '{}',  -- JSON em texto: mantém a ordem dos campos
    execucao_origem_id BIGINT REFERENCES execucao (id) ON DELETE SET NULL,
    criada_em          TIMESTAMPTZ  NOT NULL,
    iniciada_em        TIMESTAMPTZ,
    finalizada_em      TIMESTAMPTZ,
    itens_total        INT          NOT NULL DEFAULT 0,
    itens_ok           INT          NOT NULL DEFAULT 0,
    itens_falha        INT          NOT NULL DEFAULT 0,
    erro               TEXT
);
CREATE INDEX ix_execucao_fila ON execucao (status, criada_em) WHERE status = 'NA_FILA';
CREATE INDEX ix_execucao_robo ON execucao (robo_id, criada_em DESC);
CREATE INDEX ix_execucao_criada ON execucao (criada_em DESC);

ALTER TABLE arquivo ADD CONSTRAINT fk_arquivo_execucao FOREIGN KEY (execucao_id) REFERENCES execucao (id) ON DELETE SET NULL;

CREATE TABLE item_execucao (
    id           BIGSERIAL PRIMARY KEY,
    execucao_id  BIGINT      NOT NULL REFERENCES execucao (id) ON DELETE CASCADE,
    no_id        VARCHAR(40) NOT NULL,
    indice       INT         NOT NULL,
    dados        TEXT        NOT NULL,  -- JSON em texto: mantém a ordem das colunas da planilha
    status       VARCHAR(20) NOT NULL,
    erro         TEXT,
    resultado    TEXT,
    UNIQUE (execucao_id, no_id, indice)
);

CREATE TABLE passo (
    id           BIGSERIAL PRIMARY KEY,
    execucao_id  BIGINT       NOT NULL REFERENCES execucao (id) ON DELETE CASCADE,
    ordem        INT          NOT NULL,
    no_id        VARCHAR(40)  NOT NULL,
    tipo         VARCHAR(40)  NOT NULL,
    rotulo       VARCHAR(200) NOT NULL,
    item_indice  INT,
    status       VARCHAR(20)  NOT NULL,
    tentativas   INT          NOT NULL DEFAULT 1,
    iniciado_em  TIMESTAMPTZ  NOT NULL,
    duracao_ms   BIGINT       NOT NULL DEFAULT 0,
    detalhe      TEXT,
    saida        TEXT,
    tem_print    BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX ix_passo_execucao ON passo (execucao_id, ordem);

CREATE TABLE print_passo (
    passo_id  BIGINT PRIMARY KEY REFERENCES passo (id) ON DELETE CASCADE,
    imagem    BYTEA NOT NULL
);

-- Sistemas de terceiros onde os robôs trabalham ------------------------------

-- Portal do fornecedor (Distribuidora Horizonte)
CREATE TABLE portal_pedido (
    id           BIGSERIAL PRIMARY KEY,
    numero       VARCHAR(20)   NOT NULL UNIQUE,
    emitido_em   TIMESTAMPTZ   NOT NULL,
    loja         VARCHAR(120)  NOT NULL,
    itens        INT           NOT NULL,
    valor        NUMERIC(12,2) NOT NULL,
    status       VARCHAR(30)   NOT NULL,
    previsao     DATE,
    rastreio     VARCHAR(40)
);

-- Sistema de gestão antigo (cadastro de clientes)
CREATE TABLE gestao_cliente (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(20)  NOT NULL UNIQUE,
    nome         VARCHAR(150) NOT NULL,
    documento    VARCHAR(20)  NOT NULL UNIQUE,
    email        VARCHAR(150) NOT NULL,
    telefone     VARCHAR(30)  NOT NULL,
    cidade       VARCHAR(100) NOT NULL,
    uf           CHAR(2)      NOT NULL,
    criado_em    TIMESTAMPTZ  NOT NULL
);
