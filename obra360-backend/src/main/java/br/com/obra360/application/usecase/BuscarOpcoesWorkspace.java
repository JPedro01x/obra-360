package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.model.WorkspaceOptionsQuery;
import br.com.obra360.application.model.WorkspaceOption;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceOptionsReadPort;
import java.util.List;

public final class BuscarOpcoesWorkspace {
    private final WorkspaceOptionsReadPort options;
    private final CurrentTenantPort tenant;

    public BuscarOpcoesWorkspace(WorkspaceOptionsReadPort options, CurrentTenantPort tenant) {
        this.options = options;
        this.tenant = tenant;
    }

    public List<WorkspaceOption> executar(WorkspaceOptionsQuery consulta) {
        if (consulta == null || consulta.recurso() == null || consulta.recurso().isBlank() ||
            consulta.termo() == null || consulta.termo().length() > 100)
            throw new EntradaInvalidaException("Consulta de opções inválida.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return options.listar(empresaId, consulta);
    }
}
