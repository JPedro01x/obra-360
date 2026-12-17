package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record SessaoUsuarioResumo(String id, OffsetDateTime criadoEm, OffsetDateTime expiraEm, boolean atual) {}
