package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record WorkspaceAuditFilter(Long usuarioId, String acao, OffsetDateTime inicio, OffsetDateTime fim) {}
