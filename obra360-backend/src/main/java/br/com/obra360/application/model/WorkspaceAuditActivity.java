package br.com.obra360.application.model;

import java.time.Instant;

public record WorkspaceAuditActivity(Long id, Long usuarioId, String usuarioNome, String acao,
                                     String entidadeAfetada, Long entidadeId, Instant dataHora, String detalhes) {}
