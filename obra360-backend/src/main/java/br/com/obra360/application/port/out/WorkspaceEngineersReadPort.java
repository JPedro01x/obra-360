package br.com.obra360.application.port.out;

import br.com.obra360.application.model.WorkspaceEngineerOption;
import java.util.List;

public interface WorkspaceEngineersReadPort {
    List<WorkspaceEngineerOption> listar(long empresaId);
}
