package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record FalhaMensageriaRegistro(String id, String eventoId, String topico, int particao,
    long deslocamento, String hashConteudo, String tipoErro, OffsetDateTime criadoEm) {}
