package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.WorkspaceOptionsException;
import br.com.obra360.application.port.out.WorkspaceDetailsPort;
import java.util.Map;
import java.util.Set;

public final class ConsultarDetalhesWorkspace {
    private final WorkspaceDetailsPort port;

    public ConsultarDetalhesWorkspace(WorkspaceDetailsPort port) { this.port = port; }

    public Map<String, Object> executar(long empresaId, String recurso, long registroId, String secao, int pagina,
            Set<String> recursosRelacionadosPermitidos, boolean modelosPermitidos) {
        if (registroId < 1 || pagina < 0 || pagina > 100_000 || secao == null || secao.length() > 40)
            throw new WorkspaceOptionsException(WorkspaceOptionsException.Codigo.INVALIDO, "Parâmetros de detalhes inválidos.");
        if (recurso == null || recurso.isBlank())
            throw new WorkspaceOptionsException(WorkspaceOptionsException.Codigo.INVALIDO, "Recurso inválido.");
        return port.carregar(empresaId, recurso, registroId, secao, pagina,
                Set.copyOf(recursosRelacionadosPermitidos), modelosPermitidos);
    }
}
