package br.com.obra360.application.port.out;

import br.com.obra360.application.model.WorkspaceSession;
import java.util.Optional;

public interface WorkspaceSessionReadPort {
    Optional<WorkspaceSession> buscar(long empresaId, long usuarioId);
}
