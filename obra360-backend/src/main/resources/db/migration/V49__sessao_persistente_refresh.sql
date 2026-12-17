ALTER TABLE sessao_acesso ADD COLUMN refresh_token_hash VARCHAR(64);
ALTER TABLE sessao_acesso ADD COLUMN refresh_expira_em TIMESTAMP WITH TIME ZONE;

CREATE UNIQUE INDEX uk_sessao_refresh_token_hash
    ON sessao_acesso (refresh_token_hash);
