-- Esquema do Gerenciador de Eventos (SQLite). Idempotente: pode ser executado a cada inicialização.

CREATE TABLE IF NOT EXISTS usuario (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    nome          TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
    login         TEXT    NOT NULL COLLATE NOCASE UNIQUE CHECK (length(trim(login)) > 0),
    senha_hash    TEXT    NOT NULL,
    perfil        TEXT    NOT NULL CHECK (perfil IN ('ADMINISTRADOR', 'AUTOR', 'VISUALIZADOR')),
    ativo         INTEGER NOT NULL DEFAULT 1 CHECK (ativo IN (0, 1)),
    criado_em     TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS evento (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    nome          TEXT    NOT NULL CHECK (length(trim(nome)) > 0),
    data          TEXT    NOT NULL,
    local         TEXT    NOT NULL CHECK (length(trim(local)) > 0),
    descricao     TEXT,
    autor_id      INTEGER NOT NULL REFERENCES usuario (id) ON DELETE RESTRICT,
    criado_em     TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime')),
    atualizado_em TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
);
CREATE INDEX IF NOT EXISTS idx_evento_autor ON evento (autor_id);
CREATE INDEX IF NOT EXISTS idx_evento_data ON evento (data);

-- Conteúdo binário (imagens e vídeos) gravado diretamente no banco (BLOB).
CREATE TABLE IF NOT EXISTS midia (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    evento_id     INTEGER NOT NULL REFERENCES evento (id) ON DELETE CASCADE,
    tipo          TEXT    NOT NULL CHECK (tipo IN ('IMAGEM', 'VIDEO')),
    nome_arquivo  TEXT    NOT NULL,
    mime_type     TEXT    NOT NULL,
    tamanho_bytes INTEGER NOT NULL CHECK (tamanho_bytes > 0),
    conteudo      BLOB    NOT NULL,
    miniatura     BLOB,
    criado_em     TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
);
CREATE INDEX IF NOT EXISTS idx_midia_evento ON midia (evento_id);

CREATE TABLE IF NOT EXISTS compartilhamento (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    evento_id       INTEGER NOT NULL REFERENCES evento (id) ON DELETE CASCADE,
    visualizador_id INTEGER NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    criado_em       TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime')),
    UNIQUE (evento_id, visualizador_id)
);
CREATE INDEX IF NOT EXISTS idx_compartilhamento_visualizador ON compartilhamento (visualizador_id);
