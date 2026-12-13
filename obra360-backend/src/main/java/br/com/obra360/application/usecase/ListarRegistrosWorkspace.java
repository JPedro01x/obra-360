package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.WorkspaceOptionsException;
import br.com.obra360.application.port.out.WorkspaceListPort;
import java.util.Set;

public final class ListarRegistrosWorkspace {
    private static final Set<String> RECURSOS = Set.of("fornecedores", "movimentacoes", "consumos", "usuarios", "estoque",
            "documentos", "cronograma", "qualidade", "equipes", "unidades", "contratos", "cotacoes", "compras",
            "coberturas", "ordens", "garantias");
    private final WorkspaceListPort port;

    public ListarRegistrosWorkspace(WorkspaceListPort port) { this.port = port; }

    public WorkspaceListPort.Page executar(long empresaId, String recurso, int pagina, int tamanho) {
        if (!RECURSOS.contains(recurso) || pagina < 0 || pagina > 1_000_000 || tamanho < 1 || tamanho > 100)
            throw new WorkspaceOptionsException(WorkspaceOptionsException.Codigo.INVALIDO, "Filtros de listagem inválidos.");
        return port.listar(empresaId, recurso, pagina, tamanho);
    }
}
