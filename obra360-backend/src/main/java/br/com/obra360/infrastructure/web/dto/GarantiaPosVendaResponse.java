package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.GarantiaPosVendaResumo;
import java.time.OffsetDateTime;

public record GarantiaPosVendaResponse(
    Long id,
    Long unidadeImobiliariaId,
    Long usuarioClienteId,
    String codigoChamado,
    String descricaoDefeito,
    String categoriaDefeito,
    String statusChamado,
    OffsetDateTime dataAbertura,
    OffsetDateTime dataAtendimento,
    Long coberturaId,
    String situacaoCobertura,
    String motivoAvaliacao,
    Long avaliadorId,
    OffsetDateTime vistoriaEm,
    Long responsavelVistoriaId,
    Long ordemServicoId
) {
    public static GarantiaPosVendaResponse from(GarantiaPosVendaResumo model) {
        return new GarantiaPosVendaResponse(model.id(), model.unidadeImobiliariaId(), model.usuarioClienteId(),
            model.codigoChamado(), model.descricaoDefeito(), model.categoriaDefeito(), model.statusChamado(),
            model.dataAbertura(), model.dataAtendimento(), model.coberturaId(), model.situacaoCobertura(),
            model.motivoAvaliacao(), model.avaliadorId(), model.vistoriaEm(), model.responsavelVistoriaId(),
            model.ordemServicoId());
    }
}
