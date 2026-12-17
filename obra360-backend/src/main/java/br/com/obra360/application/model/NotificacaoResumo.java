package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record NotificacaoResumo(
        Long id,
        Long empresaId,
        Long usuarioId,
        String mensagem,
        String chaveEvento,
        OffsetDateTime criadoEm,
        OffsetDateTime lidoEm) {
}
