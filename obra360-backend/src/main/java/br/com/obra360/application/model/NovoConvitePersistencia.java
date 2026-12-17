package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record NovoConvitePersistencia(long empresaId, String email, String perfil, String tokenHash,
    OffsetDateTime criadoEm, OffsetDateTime expiraEm, long operadorId) {}
