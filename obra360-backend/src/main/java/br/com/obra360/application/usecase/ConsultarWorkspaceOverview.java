package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.WorkspaceOverviewPort;
import java.util.List;
import java.util.Map;

public final class ConsultarWorkspaceOverview {
    private final WorkspaceOverviewPort port;

    public ConsultarWorkspaceOverview(WorkspaceOverviewPort port) { this.port = port; }

    public WorkspaceOverviewPort.Summary resumo(long empresaId) { return port.resumo(empresaId); }
    public List<WorkspaceOverviewPort.Engenheiro> engenheiros(long empresaId) { return port.engenheiros(empresaId); }
    public Map<String, Object> sessao(long usuarioId, long empresaId) { return port.sessao(usuarioId, empresaId); }
}
