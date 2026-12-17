package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.ResumoFinanceiroProjeto;
import java.math.BigDecimal;

public record ResumoFinanceiroProjetoResponse(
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
) {
    public static ResumoFinanceiroProjetoResponse from(ResumoFinanceiroProjeto resumo) {
        return new ResumoFinanceiroProjetoResponse(resumo.investimentoAprovado(), resumo.despesasComprometidas(),
            resumo.pagamentosRegistrados(), resumo.saldoPagar(), resumo.receitasPrevistas(), resumo.recebimentosRegistrados(),
            resumo.saldoReceber(), resumo.creditosDevolucao(), resumo.despesasLiquidasComprometidas(),
            resumo.saldoOrcamento(), resumo.observacao());
    }
}
