package br.com.obra360.application.port.out;

import br.com.obra360.application.model.WorkspaceRecordsPage;

public interface WorkspaceRecordsReadPort {
    WorkspaceRecordsPage listar(long empresaId, String recurso, int pagina, int tamanho);
}
