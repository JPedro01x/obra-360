package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UnidadeImobiliariaResponse(
    Long id,
    Long projetoObraId,
    Long reservaUsuarioId,
    String codigoUnidade,
    BigDecimal areaPrivativaM2,
    BigDecimal valorTabela,
    String statusVenda,
    String sistemaAmortizacao,
    String indiceCorrecao,
    OffsetDateTime dataCriacao
) {
    public static UnidadeImobiliariaResponse from(UnidadeImobiliariaResumo model) {
        return new UnidadeImobiliariaResponse(model.id(), model.projetoObraId(), model.reservaUsuarioId(),
            model.codigoUnidade(), model.areaPrivativaM2(), model.valorTabela(), model.statusVenda(),
            model.sistemaAmortizacao(), model.indiceCorrecao(), model.dataCriacao());
    }
}
