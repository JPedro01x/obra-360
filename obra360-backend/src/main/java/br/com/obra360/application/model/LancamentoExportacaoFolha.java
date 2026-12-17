package br.com.obra360.application.model;

import java.math.BigDecimal;

public record LancamentoExportacaoFolha(String matricula, String nome, String competencia, String codigo,
    String descricao, String natureza, BigDecimal valor) {}
