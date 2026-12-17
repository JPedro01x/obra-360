package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record GarantiaPosVendaResumo(
    Long id, Long unidadeImobiliariaId, Long usuarioClienteId, String codigoChamado,
    String descricaoDefeito, String categoriaDefeito, String statusChamado,
    OffsetDateTime dataAbertura, OffsetDateTime dataAtendimento, Long coberturaId,
    String situacaoCobertura, String motivoAvaliacao, Long avaliadorId,
    OffsetDateTime vistoriaEm, Long responsavelVistoriaId, Long ordemServicoId
) {}
