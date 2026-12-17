package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ResumoOperacionalWorkspace;

public interface WorkspaceSummaryReadPort {
    ResumoOperacionalWorkspace consultar(long empresaId);
}
