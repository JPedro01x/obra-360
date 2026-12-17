package br.com.obra360.application.port.out;

import br.com.obra360.application.model.WorkspaceAuditFilter;
import br.com.obra360.application.model.WorkspaceAuditPage;

public interface WorkspaceAuditReadPort {
    WorkspaceAuditPage listar(long empresaId, WorkspaceAuditFilter filtro, int pagina, int tamanho);
}
