ALTER TABLE notificacao ADD COLUMN chave_evento VARCHAR(180);
CREATE UNIQUE INDEX uk_notificacao_evento_destinatario
    ON notificacao (empresa_id, usuario_id, chave_evento);
