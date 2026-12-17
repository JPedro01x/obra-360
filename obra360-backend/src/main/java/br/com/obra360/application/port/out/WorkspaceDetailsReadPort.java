package br.com.obra360.application.port.out;

import java.util.Map;
import java.util.Set;

public interface WorkspaceDetailsReadPort {
    Map<String, Object> consultar(long empresaId, String recurso, long registroId, String secao, int pagina,
        Set<String> recursosRelacionadosLegiveis, boolean incluirModelos);
}
