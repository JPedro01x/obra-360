package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.WorkspaceDetailsReadPort;
import java.util.Map;
import java.util.Set;

public final class ConsultarDetalhesWorkspace {
    private final WorkspaceDetailsReadPort details;
    private final CurrentTenantPort tenant;

    public ConsultarDetalhesWorkspace(WorkspaceDetailsReadPort details, CurrentTenantPort tenant) {
        this.details = details;
        this.tenant = tenant;
    }

    public Map<String, Object> executar(String recurso, Long registroId, String secao, int pagina,
        Set<String> recursosRelacionadosLegiveis, boolean incluirModelos) {
        if (recurso == null || recurso.isBlank() || registroId == null || registroId <= 0 || pagina < 0 || pagina > 100000 ||
            secao == null || secao.length() > 40 || recursosRelacionadosLegiveis == null)
            throw new EntradaInvalidaException("Parâmetros de detalhe inválidos.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return details.consultar(empresaId, recurso, registroId, secao, pagina,
            Set.copyOf(recursosRelacionadosLegiveis), incluirModelos);
    }
}
