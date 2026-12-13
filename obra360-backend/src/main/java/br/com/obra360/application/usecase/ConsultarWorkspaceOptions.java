package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.WorkspaceOptionsException;
import br.com.obra360.application.port.out.WorkspaceOptionsPort;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConsultarWorkspaceOptions {
    private static final Set<String> RECURSOS = Set.of("projetos", "equipes", "estoque", "contratos",
            "fornecedores", "usuarios", "lideres", "engenheiros", "unidades", "ordens");
    private final WorkspaceOptionsPort port;

    public ConsultarWorkspaceOptions(WorkspaceOptionsPort port) { this.port = port; }

    public List<Map<String, Object>> buscar(long empresaId, String recurso, String busca,
            Long projetoObraId, Long contratoServicoId, Long ordemServicoId) {
        validarBusca(busca);
        if (!RECURSOS.contains(recurso)) throw invalid("Recurso de opções inválido.");
        if (contratoServicoId != null && (!recurso.equals("equipes") || contratoServicoId < 1))
            throw invalid("Filtro de contrato inválido.");
        if (ordemServicoId != null && (!recurso.equals("estoque") || ordemServicoId < 1))
            throw invalid("Filtro de ordem inválido.");
        if (projetoObraId != null && (!Set.of("equipes", "estoque", "contratos", "unidades", "ordens").contains(recurso)
                || projetoObraId < 1)) throw invalid("Filtro de obra inválido.");
        return port.buscar(empresaId, recurso, busca, projetoObraId, contratoServicoId, ordemServicoId);
    }

    public List<Map<String, Object>> propostas(long empresaId, long requisicaoCompraId, String busca) {
        validarBusca(busca);
        if (requisicaoCompraId < 1) throw invalid("Requisição inválida.");
        return port.propostas(empresaId, requisicaoCompraId, busca);
    }

    private void validarBusca(String busca) {
        if (busca == null || busca.length() > 100) throw invalid("Busca inválida.");
    }

    private WorkspaceOptionsException invalid(String message) {
        return new WorkspaceOptionsException(WorkspaceOptionsException.Codigo.INVALIDO, message);
    }
}
