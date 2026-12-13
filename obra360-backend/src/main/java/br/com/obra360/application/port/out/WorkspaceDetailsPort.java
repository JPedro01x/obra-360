package br.com.obra360.application.port.out;

import java.util.Map;
import java.util.Set;

public interface WorkspaceDetailsPort {
    Map<String, Object> carregar(long empresaId, String recurso, long registroId, String secao, int pagina,
            Set<String> recursosRelacionadosPermitidos, boolean modelosPermitidos);
}
