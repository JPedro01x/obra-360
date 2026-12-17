package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.model.WorkspaceRecordsPage;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceRecordsReadPort;

public final class ListarRegistrosWorkspace {
    private final WorkspaceRecordsReadPort registros;
    private final CurrentTenantPort tenant;

    public ListarRegistrosWorkspace(WorkspaceRecordsReadPort registros, CurrentTenantPort tenant) {
        this.registros = registros;
        this.tenant = tenant;
    }

    public WorkspaceRecordsPage executar(String recurso, int pagina, int tamanho) {
        if (recurso == null || recurso.isBlank() || pagina < 0 || pagina > 1_000_000 || tamanho < 1 || tamanho > 100)
            throw new EntradaInvalidaException("Parâmetros de paginação inválidos.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return registros.listar(empresaId, recurso, pagina, tamanho);
    }
}
