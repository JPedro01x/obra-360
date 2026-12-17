package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.model.WorkspaceEngineerOption;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceEngineersReadPort;
import java.util.List;

public final class ListarEngenheirosWorkspace {
    private final WorkspaceEngineersReadPort engineers;
    private final CurrentTenantPort tenant;

    public ListarEngenheirosWorkspace(WorkspaceEngineersReadPort engineers, CurrentTenantPort tenant) {
        this.engineers = engineers;
        this.tenant = tenant;
    }

    public List<WorkspaceEngineerOption> executar() {
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return engineers.listar(empresaId);
    }
}
