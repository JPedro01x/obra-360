package br.com.obra360.application.model;

import java.math.BigDecimal;

public record ResumoFinanceiroProjeto(
    BigDecimal investimentoAprovado,
    BigDecimal despesasComprometidas,
    BigDecimal pagamentosRegistrados,
    BigDecimal saldoPagar,
    BigDecimal receitasPrevistas,
    BigDecimal recebimentosRegistrados,
    BigDecimal saldoReceber,
    BigDecimal creditosDevolucao,
    BigDecimal despesasLiquidasComprometidas,
    BigDecimal saldoOrcamento,
    String observacao
) {}
