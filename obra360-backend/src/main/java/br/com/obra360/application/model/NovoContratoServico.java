package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NovoContratoServico(Long projetoObraId, Long fornecedorB2bId, String numeroContrato,
    BigDecimal valorTotal, BigDecimal retencaoTecnicaPct, Integer tempoLimiteSlaHoras,
    Boolean ativo, LocalDate dataInicio, LocalDate dataTermino) {}
