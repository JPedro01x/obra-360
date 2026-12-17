package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record FalhaMensageriaResumo(String id, Long empresaId, String eventoId, String topico, int particao,
    long deslocamento, String hashConteudo, String tipoErro, OffsetDateTime criadoEm,
    OffsetDateTime resolvidoEm, Long operadorId) {}
