package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.model.ResumoOperacionalWorkspace;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceSummaryReadPort;

public final class ConsultarResumoWorkspace {
    private final WorkspaceSummaryReadPort summary;
    private final CurrentTenantPort tenant;

    public ConsultarResumoWorkspace(WorkspaceSummaryReadPort summary, CurrentTenantPort tenant) {
        this.summary = summary;
        this.tenant = tenant;
    }

    public ResumoOperacionalWorkspace executar() {
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return summary.consultar(empresaId);
    }
}
