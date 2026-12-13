ALTER TABLE modelo_referencia ALTER COLUMN arquivo_key DROP NOT NULL;
CREATE TABLE modelo_referencia_arquivo (
    referencia_id BIGINT PRIMARY KEY REFERENCES modelo_referencia(id),
    conteudo BYTEA NOT NULL
);
