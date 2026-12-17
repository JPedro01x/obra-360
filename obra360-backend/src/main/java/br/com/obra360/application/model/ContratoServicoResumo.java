package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ContratoServicoResumo(Long id, Long empresaId, Long projetoObraId, Long fornecedorB2bId,
    String numeroContrato, BigDecimal valorTotal, BigDecimal retencaoTecnicaPct, Integer tempoLimiteSlaHoras,
    boolean ativo, LocalDate dataInicio, LocalDate dataTermino, OffsetDateTime dataCriacao) {}
