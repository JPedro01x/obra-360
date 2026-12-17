package br.com.obra360.application.model;

import java.math.BigDecimal;

public record NovaUnidadeImobiliaria(
    Long projetoObraId, Long reservaUsuarioId, String codigoUnidade, BigDecimal areaPrivativaM2,
    BigDecimal valorTabela, String statusVenda, String sistemaAmortizacao, String indiceCorrecao
) {}
