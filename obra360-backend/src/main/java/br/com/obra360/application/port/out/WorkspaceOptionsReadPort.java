package br.com.obra360.application.port.out;

import br.com.obra360.application.model.WorkspaceOptionsQuery;
import br.com.obra360.application.model.WorkspaceOption;
import java.util.List;

public interface WorkspaceOptionsReadPort {
    List<WorkspaceOption> listar(long empresaId, WorkspaceOptionsQuery consulta);
}
