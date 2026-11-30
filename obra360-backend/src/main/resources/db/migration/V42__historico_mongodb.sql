ALTER TABLE log_auditoria ADD COLUMN projetado_mongodb BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX idx_auditoria_projecao ON log_auditoria (projetado_mongodb, id);
