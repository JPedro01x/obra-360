package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.AtendimentoResumo;
import java.time.OffsetDateTime;

public record AtendimentoResponse(
    Long id,
    Long empresaId,
    Long usuarioId,
    String categoria,
    String assunto,
    String descricao,
    String status,
    String resposta,
    OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm,
    long versao
) {
    public static AtendimentoResponse from(AtendimentoResumo model) {
        return new AtendimentoResponse(model.id(), model.empresaId(), model.usuarioId(),
            model.categoria(), model.assunto(), model.descricao(), model.status(),
            model.resposta(), model.criadoEm(), model.atualizadoEm(), model.versao());
    }
}
