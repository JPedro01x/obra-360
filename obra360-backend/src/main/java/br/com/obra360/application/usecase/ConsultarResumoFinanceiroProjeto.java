package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.model.ResumoFinanceiroProjeto;
import br.com.obra360.application.port.out.ConsultarResumoFinanceiroProjetoPort;
import br.com.obra360.application.port.out.CurrentTenantPort;

public final class ConsultarResumoFinanceiroProjeto {
    private final ConsultarResumoFinanceiroProjetoPort resumo;
    private final CurrentTenantPort tenant;

    public ConsultarResumoFinanceiroProjeto(ConsultarResumoFinanceiroProjetoPort resumo, CurrentTenantPort tenant) {
        this.resumo = resumo;
        this.tenant = tenant;
    }

    public ResumoFinanceiroProjeto executar(Long projetoId) {
        if (projetoId == null || projetoId <= 0) throw new EntradaInvalidaException("Projeto inválido.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return resumo.consultar(empresaId, projetoId);
    }
}
