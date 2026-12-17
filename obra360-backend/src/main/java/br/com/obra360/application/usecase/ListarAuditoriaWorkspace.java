package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.model.WorkspaceAuditFilter;
import br.com.obra360.application.model.WorkspaceAuditPage;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceAuditReadPort;

public final class ListarAuditoriaWorkspace {
    private final WorkspaceAuditReadPort audit;
    private final CurrentTenantPort tenant;

    public ListarAuditoriaWorkspace(WorkspaceAuditReadPort audit, CurrentTenantPort tenant) {
        this.audit = audit;
        this.tenant = tenant;
    }

    public WorkspaceAuditPage executar(WorkspaceAuditFilter filtro, int pagina, int tamanho) {
        if (pagina < 0 || pagina > 1_000_000 || tamanho < 1 || tamanho > 100 || filtro == null ||
            (filtro.usuarioId() != null && filtro.usuarioId() < 1) ||
            (filtro.acao() != null && filtro.acao().length() > 50) ||
            (filtro.inicio() != null && filtro.fim() != null && !filtro.inicio().isBefore(filtro.fim())))
            throw new EntradaInvalidaException("Filtros de auditoria inválidos.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId < 1) throw new AcessoNegadoException();
        return audit.listar(empresaId, filtro, pagina, tamanho);
    }
}
