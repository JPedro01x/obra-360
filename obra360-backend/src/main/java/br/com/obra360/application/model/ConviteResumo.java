package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record ConviteResumo(String id, String email, String perfil, OffsetDateTime expiraEm,
    boolean usado, boolean revogado) {}
